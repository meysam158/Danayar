package com.example.ui.viewmodel

import com.example.core.BazaarBilling

import com.example.core.AdPlacementConfig
import com.example.core.PaymentProvider
import com.example.core.PaymentVerificationState
import com.example.core.VipPlanId
import com.example.data.local.AppSettingsState
import com.example.data.local.DiagnosticRecommendationEntity
import com.example.data.local.DownloadedLessonEntity
import com.example.data.local.FlashcardMasteryEntity
import com.example.data.local.PurchaseRecordEntity
import com.example.domain.assessment.AdaptiveSessionSnapshot
import com.example.domain.assessment.AttemptComparisonSummary
import com.example.domain.assessment.DiagnosticEntryStatus
import com.example.domain.assessment.DiagnosticQuestion
import com.example.domain.assessment.DiagnosticReport
import com.example.domain.assessment.PersonalizedPlanOverview
import com.example.domain.model.AchievementBadge
import com.example.domain.model.ClassroomDoc
import com.example.domain.model.DailyMission
import com.example.domain.model.DanayarNotification
import com.example.domain.model.ExamAttemptDoc
import com.example.domain.model.LeaderboardEntry
import com.example.domain.model.LessonProgressDoc
import com.example.domain.model.StudentProfile

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(
        val question: String,
        val text: String,
        val isGrounded: Boolean,
        val citation: String
    ) : AiUiState
    data class Success(
        val question: String,
        val text: String,
        val isGrounded: Boolean,
        val citation: String
    ) : AiUiState
    data class Error(val message: String) : AiUiState
}

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isGrounded: Boolean = true,
    val sourceCitation: String = ""
)

data class LatestExamOutcome(
    val examId: String,
    val examTitle: String,
    val scorePercent: Int,
    val correctCount: Int,
    val totalQuestions: Int,
    val durationSeconds: Int,
    val weakTopics: List<String>
)

data class PaymentGatewayState(
    val itemId: String = "",
    val itemTitle: String = "",
    val itemType: String = "VIP_PLAN",
    val provider: PaymentProvider = PaymentProvider.CAFE_BAZAAR,
    val verificationState: PaymentVerificationState = PaymentVerificationState.NOT_STARTED,
    val detailMessage: String = ""
)

data class DiagnosticUiState(
    val entryStatus: DiagnosticEntryStatus = DiagnosticEntryStatus.NOT_STARTED,
    val activeSession: AdaptiveSessionSnapshot? = null,
    val activeQuestionPool: Map<String, DiagnosticQuestion> = emptyMap(),
    val pausedSessions: List<AdaptiveSessionSnapshot> = emptyList(),
    val diagnosticReports: List<DiagnosticReport> = emptyList(),
    val selectedReport: DiagnosticReport? = null,
    val comparisonSummary: AttemptComparisonSummary? = null,
    val persistedRecommendations: List<DiagnosticRecommendationEntity> = emptyList(),
    val personalizedPlan: PersonalizedPlanOverview? = null
)

data class DanayarMainUiState(
    val isAuthenticated: Boolean = false,
    val isGuestMode: Boolean = false,
    val isOnline: Boolean = true,
    val profile: StudentProfile = StudentProfile(),
    val lessonProgress: Map<String, LessonProgressDoc> = emptyMap(),
    val downloadedLessons: Map<String, DownloadedLessonEntity> = emptyMap(),
    val examAttempts: List<ExamAttemptDoc> = emptyList(),
    val flashcardMastery: Map<String, FlashcardMasteryEntity> = emptyMap(),
    val purchaseRecords: List<PurchaseRecordEntity> = emptyList(),
    val classrooms: List<ClassroomDoc> = emptyList(),
    val settings: AppSettingsState = AppSettingsState(),
    val diagnostic: DiagnosticUiState = DiagnosticUiState(),
    val adConfig: AdPlacementConfig = AdPlacementConfig(),
    val dailyStudyMinutesDone: Int = 18,
    val missions: List<DailyMission> = emptyList(),
    val achievements: List<AchievementBadge> = emptyList(),
    val leaderboard: List<LeaderboardEntry> = emptyList(),
    val notifications: List<DanayarNotification> = emptyList(),
    val syncErrorMessage: String? = null,
    val userNotice: String? = null
) {
    val isVip: Boolean
        get() = VipPlanId.fromRaw(profile.vipPlan) != VipPlanId.FREE || BazaarBilling.isVip

    val dailyAiLimit: Int
        get() = when (VipPlanId.fromRaw(profile.vipPlan)) {
            VipPlanId.FREE -> 5 + (profile.dailyRewardedAdsUsed.toInt() * 2)
            VipPlanId.VIP_MONTHLY -> 40
            VipPlanId.VIP_QUARTERLY -> 60
            VipPlanId.VIP_SEMIANNUAL -> 80
            VipPlanId.VIP_ANNUAL, VipPlanId.FAMILY_VIP -> 120
        }

    val remainingAiQuestions: Int
        get() = (dailyAiLimit - profile.dailyAiQuestionsUsed.toInt()).coerceAtLeast(0)
}
