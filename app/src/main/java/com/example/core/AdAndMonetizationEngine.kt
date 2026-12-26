package com.example.core

enum class VipPlanId(val firestoreValue: String, val titleFa: String, val durationMonths: Int) {
    FREE("FREE", "طرح رایگان دانایار", 0),
    VIP_MONTHLY("VIP_MONTHLY", "دانایار VIP یک‌ماهه", 1),
    VIP_QUARTERLY("VIP_QUARTERLY", "دانایار VIP سه‌ماهه", 3),
    VIP_SEMIANNUAL("VIP_SEMIANNUAL", "دانایار VIP شش‌ماهه", 6),
    VIP_ANNUAL("VIP_ANNUAL", "دانایار VIP یک‌ساله", 12),
    FAMILY_VIP("FAMILY_VIP", "اشتراک خانواده دانایار", 12);

    companion object {
        fun fromRaw(raw: String): VipPlanId =
            entries.firstOrNull { it.firestoreValue == raw } ?: FREE
    }
}

data class RemotePricingPlan(
    val planId: VipPlanId,
    val titleFa: String,
    val subtitleFa: String,
    val priceToman: Long?, // Null when awaiting remote admin config sync
    val discountPercent: Int,
    val aiDailyLimit: Int,
    val features: List<String>,
    val isPopular: Boolean = false,
    val remoteConfigVersion: String = "v1-pending-admin-sync"
)

data class EducationalPackage(
    val packageId: String,
    val titleFa: String,
    val descriptionFa: String,
    val targetGrade: Int,
    val trackLabel: String,
    val priceToman: Long?,
    val validityDays: Int,
    val includedChaptersCount: Int,
    val includedExamsCount: Int,
    val category: String
)

enum class PaymentProvider(val titleFa: String) {
    CAFE_BAZAAR("پرداخت درون‌برنامه‌ای کافه‌بازار"),
    MYKET("پرداخت درون‌برنامه‌ای مایکت"),
    ZARINPAL("درگاه پرداخت شتابی زرین‌پال")
}

enum class PaymentVerificationState(val titleFa: String) {
    NOT_STARTED("در انتظار اتصال به درگاه پرداخت"),
    AWAITING_GATEWAY_CONFIRMATION("در انتظار تأیید سمت سرور و درگاه"),
    RESTORE_CHECK_PENDING("درخواست بازیابی خرید ثبت شد؛ نیاز به اتصال سرور"),
    NOT_CONFIGURED("پرداخت هنوز به فروشگاه متصل نشده است"),
}

enum class AdPlacement(val titleFa: String) {
    DISCOVERY_NATIVE("فهرست بسته‌های آموزشی (تبلیغ بومی)"),
    NON_CRITICAL_BANNER("بنر پایین صفحه اصلی (غیرمزاحم)"),
    MISSIONS_REWARDED("ویدیوی جایزه‌دار مأموریت‌ها")
}

enum class RewardedUnlockType(val titleFa: String) {
    EXTRA_AI_QUESTION("۲ پرسش اضافه معلم هوشمند"),
    BONUS_XP("۳۰ امتیاز تجربه (XP) اضافه"),
    PRACTICE_SESSION("یک نشست تمرین تکمیلی")
}

data class AdPlacementConfig(
    val discoveryNativeEnabled: Boolean = true,
    val homeBannerEnabled: Boolean = true,
    val rewardedAdsEnabled: Boolean = true,
    val maxDailyRewardedAds: Int = 3,
    val childDirectedSafeMode: Boolean = true
)

/**
 * Advertising abstraction layer ready for Iranian ad networks (Tapsell / Adivery / Magnet)
 * without fabricating SDK credentials or fake ad impressions.
 */
interface AdNetworkAdapter {
    val networkName: String
    val isSdkConfigured: Boolean

    fun canShowAd(
        placement: AdPlacement,
        isVipUser: Boolean,
        isLessonOrExamActive: Boolean,
        dailyRewardsUsed: Int,
        config: AdPlacementConfig
    ): Boolean {
        if (isVipUser) return false
        if (isLessonOrExamActive) return false // Rules 1 & 2: Never interrupt active lessons or exams
        return when (placement) {
            AdPlacement.DISCOVERY_NATIVE -> config.discoveryNativeEnabled
            AdPlacement.NON_CRITICAL_BANNER -> config.homeBannerEnabled
            AdPlacement.MISSIONS_REWARDED ->
                config.rewardedAdsEnabled && dailyRewardsUsed < config.maxDailyRewardedAds
        }
    }
}

class UnconfiguredIranianAdAdapter : AdNetworkAdapter {
    override val networkName: String = "Tapsell / Adivery Adapter (در انتظار شناسه پنل مدیریت)"
    override val isSdkConfigured: Boolean = false
}

object MonetizationCatalogDefaults {
    fun getRemoteConfigPlans(): List<RemotePricingPlan> = listOf(
        RemotePricingPlan(
            planId = VipPlanId.VIP_MONTHLY,
            titleFa = "دانایار VIP یک‌ماهه",
            subtitleFa = "مناسب آمادگی امتحانات میان‌ترم",
            priceToman = null, // Managed remotely via Admin Panel
            discountPercent = 0,
            aiDailyLimit = 40,
            features = listOf(
                "۴۰ پرسش روزانه از معلم هوشمند + حل تصویری",
                "تحلیل پیشرفته کارنامه و نقاط ضعف",
                "برنامه مطالعه شخصی‌سازی‌شده",
                "حذف کامل تبلیغات"
            )
        ),
        RemotePricingPlan(
            planId = VipPlanId.VIP_QUARTERLY,
            titleFa = "دانایار VIP سه‌ماهه",
            subtitleFa = "پوشش کامل یک فصل تحصیلی",
            priceToman = null,
            discountPercent = 15,
            aiDailyLimit = 60,
            isPopular = true,
            features = listOf(
                "۶۰ پرسش روزانه از معلم هوشمند + حل گام‌به‌گام",
                "دسترسی کامل به بانک سؤالات امتحانی",
                "نشان‌ها و تم‌های ویژه VIP",
                "محیط کاملاً بدون تبلیغ"
            )
        ),
        RemotePricingPlan(
            planId = VipPlanId.VIP_SEMIANNUAL,
            titleFa = "دانایار VIP شش‌ماهه",
            subtitleFa = "ویژه آمادگی نوبت اول و دوم",
            priceToman = null,
            discountPercent = 25,
            aiDailyLimit = 80,
            features = listOf(
                "۸۰ پرسش روزانه + تمرین‌های تکمیلی هوشمند",
                "تحلیل روند پیشرفت ماهانه",
                "حذف کامل تبلیغات"
            )
        ),
        RemotePricingPlan(
            planId = VipPlanId.VIP_ANNUAL,
            titleFa = "دانایار VIP یک‌ساله",
            subtitleFa = "همراه کامل سال تحصیلی ۱۴۰۴–۱۴۰۳",
            priceToman = null,
            discountPercent = 35,
            aiDailyLimit = 120,
            features = listOf(
                "۱۲۰ پرسش روزانه معلم هوشمند و حل تصویری",
                "دسترسی کامل به بسته‌های مرور نهایی",
                "پشتیبانی اولویت‌دار آموزشی",
                "محیط کاملاً بدون تبلیغ"
            )
        )
    )

    fun getPackages(): List<EducationalPackage> = listOf(
        EducationalPackage(
            packageId = "pkg_math_10_final",
            titleFa = "بسته آمادگی امتحان نهایی ریاضی دهم",
            descriptionFa = "مرور کامل فصل‌های ۱ تا ۵ به همراه نمونه سؤالات تشریحی و کلید پاسخ",
            targetGrade = 10,
            trackLabel = "ریاضی و فیزیک / علوم تجربی",
            priceToman = null,
            validityDays = 180,
            includedChaptersCount = 5,
            includedExamsCount = 6,
            category = "امتحان نهایی"
        ),
        EducationalPackage(
            packageId = "pkg_physics_11_master",
            titleFa = "بسته تسلط بر فیزیک یازدهم",
            descriptionFa = "آموزش مفهومی الکتریسیته ساکن و مدارهای الکتریکی با تمرین‌های گام‌به‌گام",
            targetGrade = 11,
            trackLabel = "ریاضی و فیزیک / علوم تجربی",
            priceToman = null,
            validityDays = 180,
            includedChaptersCount = 3,
            includedExamsCount = 4,
            category = "تخصصی درس"
        ),
        EducationalPackage(
            packageId = "pkg_grade_9_selection",
            titleFa = "بسته جامع آمادگی انتخاب رشته نهم",
            descriptionFa = "تقویت ریاضی و علوم نهم همراه با آزمون‌های شبیه‌ساز هدایت تحصیلی",
            targetGrade = 9,
            trackLabel = "متوسطه اول",
            priceToman = null,
            validityDays = 365,
            includedChaptersCount = 8,
            includedExamsCount = 10,
            category = "پایه‌ای"
        )
    )
}
