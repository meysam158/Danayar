package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AdPlacement
import com.example.core.PaymentProvider
import com.example.core.PaymentVerificationState
import com.example.core.RewardedUnlockType
import com.example.core.UnconfiguredIranianAdAdapter
import com.example.data.local.AppSettingsState
import com.example.data.local.DanayarDao
import com.example.data.local.DiagnosticAttemptEntity
import com.example.data.local.DiagnosticRecommendationEntity
import com.example.data.local.DiagnosticRepository
import com.example.data.local.DownloadedLessonEntity
import com.example.data.local.FlashcardMasteryEntity
import com.example.data.local.GuestProfileEntity
import com.example.data.local.LocalExamAttemptEntity
import com.example.data.local.LocalLessonProgressEntity
import com.example.data.local.PausedDiagnosticSessionEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.PurchaseRecordEntity
import com.example.data.local.TextbookCurriculumRepository
import com.example.data.local.ThemeMode
import com.example.data.remote.DanayarAiRepository
import com.example.data.remote.DanayarFirestoreRepository
import com.example.domain.assessment.AdaptiveDiagnosticEngine
import com.example.domain.assessment.AdaptiveSessionSnapshot
import com.example.domain.assessment.DiagnosticEntryStatus
import com.example.domain.assessment.DiagnosticMode
import com.example.domain.assessment.DiagnosticQuestion
import com.example.domain.assessment.DiagnosticReport
import com.example.domain.model.AcademicTrack
import com.example.domain.model.AchievementBadge
import com.example.domain.model.AiTutorSessionDoc
import com.example.domain.model.ClassroomDoc
import com.example.domain.model.DailyMission
import com.example.domain.model.DanayarNotification
import com.example.domain.model.ExamAttemptDoc
import com.example.domain.model.ExamDefinition
import com.example.domain.model.LeaderboardEntry
import com.example.domain.model.LearningStyle
import com.example.domain.model.LeagueTier
import com.example.domain.model.Lesson
import com.example.domain.model.LessonNodeStatus
import com.example.domain.model.LessonProgressDoc
import com.example.domain.model.StudentProfile
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "DanayarVM"

class DanayarViewModel(
    private val appContext: Context,
    private val currentUserId: String?,
    val curriculumRepo: TextbookCurriculumRepository,
    val diagnosticRepo: DiagnosticRepository,
    private val firestoreRepo: DanayarFirestoreRepository?,
    private val aiRepo: DanayarAiRepository,
    private val dao: DanayarDao,
    private val prefs: PreferencesManager
) : ViewModel() {

    private val adAdapter = UnconfiguredIranianAdAdapter()

    private val _isOnline = MutableStateFlow(checkCurrentlyOnline())
    private val _syncError = MutableStateFlow<String?>(null)
    private val _userNotice = MutableStateFlow<String?>(null)
    private val _claimedMissions = MutableStateFlow<Set<String>>(emptySet())
    private val _notifications = MutableStateFlow(defaultNotifications())
    private val _parentUnlocked = MutableStateFlow(false)
    val parentUnlocked: StateFlow<Boolean> = _parentUnlocked.asStateFlow()

    private val _aiUiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiUiState: StateFlow<AiUiState> = _aiUiState.asStateFlow()

    private val _aiChatHistory = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val aiChatHistory: StateFlow<List<AiChatMessage>> = _aiChatHistory.asStateFlow()

    private val _latestExamOutcome = MutableStateFlow<LatestExamOutcome?>(null)
    val latestExamOutcome: StateFlow<LatestExamOutcome?> = _latestExamOutcome.asStateFlow()

    private val _paymentState = MutableStateFlow(PaymentGatewayState())
    val paymentState: StateFlow<PaymentGatewayState> = _paymentState.asStateFlow()

    private val _activeDiagnosticSession = MutableStateFlow<AdaptiveSessionSnapshot?>(null)
    private val _activeDiagnosticPool = MutableStateFlow<Map<String, DiagnosticQuestion>>(emptyMap())
    private val _selectedReportId = MutableStateFlow<String?>(null)

    private val aiConversationContents = mutableListOf<Content>()

    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _isOnline.value = true
        }
        override fun onLost(network: Network) {
            _isOnline.value = checkCurrentlyOnline()
        }
    }

    init {
        try {
            connectivityManager?.registerDefaultNetworkCallback(networkCallback)
        } catch (e: Exception) {
            Log.w(TAG, "Connectivity callback registration failed", e)
        }
    }

    override fun onCleared() {
        super.onCleared()
        try {
            connectivityManager?.unregisterNetworkCallback(networkCallback)
        } catch (_: Exception) {
        }
    }

    private fun checkCurrentlyOnline(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    // Two-tier Firestore flow unwrapping helper
    private fun <T> Flow<T>.unwrapFirestoreErrors(fallback: T, label: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Stream error in $label", root)
            _syncError.value = root.localizedMessage ?: "خطا در همگام‌سازی ابری ($label)"
            emit(fallback)
        }

    private val profileFlow: Flow<StudentProfile> =
        if (!currentUserId.isNullOrBlank() && firestoreRepo != null) {
            firestoreRepo.observeStudentProfile(currentUserId)
                .map { it ?: StudentProfile(userId = currentUserId) }
                .unwrapFirestoreErrors(StudentProfile(userId = currentUserId), "profile")
        } else {
            dao.observeGuestProfile().map { entity ->
                entity?.toDomain() ?: StudentProfile(userId = "local_guest")
            }
        }

    private val lessonProgressFlow: Flow<Map<String, LessonProgressDoc>> =
        if (!currentUserId.isNullOrBlank() && firestoreRepo != null) {
            firestoreRepo.observeLessonProgress(currentUserId)
                .map { list -> list.associateBy { it.lessonId } }
                .unwrapFirestoreErrors(emptyMap(), "lessonProgress")
        } else {
            dao.observeAllLessonProgress().map { list ->
                list.associate { it.lessonId to it.toDomain() }
            }
        }

    private val examAttemptsFlow: Flow<List<ExamAttemptDoc>> =
        if (!currentUserId.isNullOrBlank() && firestoreRepo != null) {
            firestoreRepo.observeExamAttempts(currentUserId)
                .unwrapFirestoreErrors(emptyList(), "examAttempts")
        } else {
            dao.observeExamAttempts().map { list -> list.map { it.toDomain() } }
        }

    private val classroomsFlow: Flow<List<ClassroomDoc>> =
        if (!currentUserId.isNullOrBlank() && firestoreRepo != null) {
            firestoreRepo.observeTeacherClassrooms(currentUserId)
                .unwrapFirestoreErrors(emptyList(), "classrooms")
        } else {
            flowOf(emptyList())
        }

    private val localDataFlow = combine(
        dao.observeDownloadedLessons().map { list -> list.associateBy { it.lessonId } },
        dao.observeFlashcardMastery().map { list -> list.associateBy { it.flashcardId } },
        dao.observePurchaseRecords(),
        prefs.settingsFlow
    ) { downloaded, flashcards, purchases, settings ->
        LocalDataBundle(downloaded, flashcards, purchases, settings)
    }

    private val diagnosticPersistFlow = combine(
        dao.observePausedDiagnosticSessions().map { list ->
            list.mapNotNull { diagnosticRepo.decodeSession(it.sessionJson) }
        },
        dao.observeDiagnosticAttempts().map { list ->
            list.mapNotNull { diagnosticRepo.decodeReport(it.reportJson) }
        },
        dao.observeDiagnosticRecommendations(),
        _activeDiagnosticSession,
        _activeDiagnosticPool,
        _selectedReportId
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val paused = arr[0] as List<AdaptiveSessionSnapshot>
        @Suppress("UNCHECKED_CAST")
        val reports = arr[1] as List<DiagnosticReport>
        @Suppress("UNCHECKED_CAST")
        val recs = arr[2] as List<DiagnosticRecommendationEntity>
        val active = arr[3] as AdaptiveSessionSnapshot?
        @Suppress("UNCHECKED_CAST")
        val pool = arr[4] as Map<String, DiagnosticQuestion>
        val selectedId = arr[5] as String?
        DiagnosticPersistBundle(paused, reports, recs, active, pool, selectedId)
    }

    private val metaDataFlow = combine(
        _isOnline,
        _syncError,
        _userNotice,
        _claimedMissions,
        _notifications
    ) { online, syncErr, notice, claimed, notifs ->
        MetaBundle(online, syncErr, notice, claimed, notifs)
    }

    val uiState: StateFlow<DanayarMainUiState> = combine(
        profileFlow,
        lessonProgressFlow,
        examAttemptsFlow,
        classroomsFlow,
        localDataFlow,
        metaDataFlow,
        diagnosticPersistFlow
    ) { arr ->
        val profile = arr[0] as StudentProfile
        @Suppress("UNCHECKED_CAST")
        val progress = arr[1] as Map<String, LessonProgressDoc>
        @Suppress("UNCHECKED_CAST")
        val exams = arr[2] as List<ExamAttemptDoc>
        @Suppress("UNCHECKED_CAST")
        val classrooms = arr[3] as List<ClassroomDoc>
        val local = arr[4] as LocalDataBundle
        val meta = arr[5] as MetaBundle
        val diagPersist = arr[6] as DiagnosticPersistBundle

        val completedCount = progress.values.count {
            it.status == LessonNodeStatus.COMPLETED.name || it.status == LessonNodeStatus.PERFECT.name
        }
        val perfectCount = progress.values.count { it.status == LessonNodeStatus.PERFECT.name }

        val entryStatus = when {
            diagPersist.reports.isNotEmpty() -> DiagnosticEntryStatus.COMPLETED
            diagPersist.pausedSessions.isNotEmpty() || diagPersist.activeSession != null -> DiagnosticEntryStatus.IN_PROGRESS
            else -> DiagnosticEntryStatus.entries.firstOrNull { it.name == local.settings.diagnosticEntryStatus }
                ?: DiagnosticEntryStatus.NOT_STARTED
        }

        val activeGradeSubjects = curriculumRepo.getSubjectsForGradeAndTrack(profile.grade, profile.academicTrack)
        val latestReport = diagPersist.reports.firstOrNull()
        val selectedReport = diagPersist.selectedReportId?.let { id ->
            diagPersist.reports.firstOrNull { it.attemptId == id }
        } ?: latestReport

        val completedRecLessonIds = diagPersist.persistedRecommendations
            .filter { it.completed }
            .map { it.lessonId }
            .toSet()

        val reportWithCompletion = selectedReport?.let { rep ->
            rep.copy(
                recommendations = rep.recommendations.map { r ->
                    if (r.lessonId in completedRecLessonIds ||
                        progress[r.lessonId]?.status in listOf(LessonNodeStatus.COMPLETED.name, LessonNodeStatus.PERFECT.name)
                    ) {
                        r.copy(completed = true)
                    } else r
                }
            )
        }

        val comparison = if (diagPersist.reports.size >= 2) {
            val latest = diagPersist.reports[0]
            val previous = diagPersist.reports.drop(1).firstOrNull {
                it.grade == latest.grade && (it.subjectIds == latest.subjectIds || it.mode == latest.mode)
            } ?: diagPersist.reports[1]
            AdaptiveDiagnosticEngine.compareAttempts(previous, latest)
        } else null

        val personalizedPlan = AdaptiveDiagnosticEngine.buildPersonalizedPlan(
            grade = profile.grade,
            trackId = profile.academicTrack,
            selectedSubjectIds = profile.selectedSubjects,
            subjects = activeGradeSubjects,
            latestReport = reportWithCompletion,
            lessonProgress = progress
        )

        val diagnosticUiState = DiagnosticUiState(
            entryStatus = entryStatus,
            activeSession = diagPersist.activeSession,
            activeQuestionPool = diagPersist.activePool,
            pausedSessions = diagPersist.pausedSessions,
            diagnosticReports = diagPersist.reports,
            selectedReport = reportWithCompletion,
            comparisonSummary = comparison,
            persistedRecommendations = diagPersist.persistedRecommendations,
            personalizedPlan = personalizedPlan
        )

        val missions = buildMissions(
            completedLessons = completedCount,
            examsTaken = exams.size + diagPersist.reports.size,
            aiAsked = profile.dailyAiQuestionsUsed.toInt(),
            claimedIds = meta.claimedMissions
        )
        val badges = buildBadges(
            xp = profile.xp.toInt(),
            streak = profile.streakDays.toInt(),
            completedLessons = completedCount,
            perfectLessons = perfectCount,
            examsTaken = exams.size + diagPersist.reports.size
        )
        val board = buildLeaderboard(profile)

        DanayarMainUiState(
            isAuthenticated = !currentUserId.isNullOrBlank(),
            isGuestMode = currentUserId.isNullOrBlank() && local.settings.guestModeActive,
            isOnline = meta.isOnline,
            profile = profile,
            lessonProgress = progress,
            downloadedLessons = local.downloaded,
            examAttempts = exams,
            flashcardMastery = local.flashcards,
            purchaseRecords = local.purchases,
            classrooms = classrooms,
            settings = local.settings,
            diagnostic = diagnosticUiState,
            dailyStudyMinutesDone = (completedCount * 10 + (exams.size + diagPersist.reports.size) * 8).coerceAtLeast(10),
            missions = missions,
            achievements = badges,
            leaderboard = board,
            notifications = meta.notifications,
            syncErrorMessage = meta.syncError,
            userNotice = meta.userNotice
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = DanayarMainUiState(isAuthenticated = !currentUserId.isNullOrBlank())
    )

    fun clearNotices() {
        _syncError.value = null
        _userNotice.value = null
    }

    fun enableGuestMode(displayName: String = "دانش‌آموز مهمان") {
        viewModelScope.launch {
            prefs.setGuestModeActive(true)
            val current = uiState.value.profile
            dao.upsertGuestProfile(
                current.copy(displayName = displayName.trim().ifBlank { "دانش‌آموز مهمان" })
                    .toEntity()
            )
        }
    }

    fun saveOnboardingData(
        displayName: String,
        grade: Int,
        trackId: String,
        selectedSubjects: List<String>,
        dailyGoalMinutes: Int,
        learningStyle: LearningStyle,
        parentPinEnabled: Boolean,
        completed: Boolean
    ) {
        viewModelScope.launch {
            val current = uiState.value.profile
            val isNew = current.createdAt == null && !current.onboardingCompleted
            val updated = current.copy(
                displayName = displayName.trim().ifBlank { "دانش‌آموز دانایار" },
                grade = grade.coerceIn(7, 12),
                academicTrack = trackId,
                selectedSubjects = selectedSubjects,
                dailyGoalMinutes = dailyGoalMinutes.coerceIn(5, 300),
                learningStyle = learningStyle.name,
                parentPinEnabled = parentPinEnabled,
                onboardingCompleted = completed
            )
            persistProfile(updated, isNew = isNew)
        }
    }

    fun updateGradeAndTrack(grade: Int, track: AcademicTrack) {
        viewModelScope.launch {
            val current = uiState.value.profile
            persistProfile(current.copy(grade = grade, academicTrack = track.id), isNew = false)
        }
    }

    private suspend fun persistProfile(updated: StudentProfile, isNew: Boolean) {
        if (!currentUserId.isNullOrBlank() && firestoreRepo != null) {
            val res = firestoreRepo.saveOrUpdateProfile(updated, isNew = isNew)
            res.onFailure { e ->
                _syncError.value = e.localizedMessage ?: "خطا در ذخیره پروفایل ابری"
            }
        } else {
            dao.upsertGuestProfile(updated.toEntity())
        }
    }

    fun recordLessonCompletion(
        lesson: Lesson,
        scorePercent: Int,
        mistakesCount: Int
    ) {
        viewModelScope.launch {
            val status = when {
                scorePercent == 100 && mistakesCount == 0 -> LessonNodeStatus.PERFECT
                scorePercent >= 60 -> LessonNodeStatus.COMPLETED
                else -> LessonNodeStatus.REVIEW_REQUIRED
            }
            val earnedXp = if (status == LessonNodeStatus.PERFECT) lesson.xpReward + 15 else lesson.xpReward
            val earnedDiamonds = if (status == LessonNodeStatus.PERFECT) 10L else 5L

            if (!currentUserId.isNullOrBlank() && firestoreRepo != null) {
                firestoreRepo.upsertLessonProgress(
                    LessonProgressDoc(
                        userId = currentUserId,
                        lessonId = lesson.id,
                        subjectId = lesson.subjectId,
                        chapterId = lesson.chapterId,
                        status = status.name,
                        bestScorePercent = scorePercent.toLong(),
                        xpEarned = earnedXp.toLong(),
                        mistakesCount = mistakesCount.toLong()
                    )
                )
            } else {
                dao.upsertLessonProgress(
                    LocalLessonProgressEntity(
                        lessonId = lesson.id,
                        subjectId = lesson.subjectId,
                        chapterId = lesson.chapterId,
                        status = status.name,
                        bestScorePercent = scorePercent,
                        xpEarned = earnedXp,
                        mistakesCount = mistakesCount,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            }

            if (status == LessonNodeStatus.COMPLETED || status == LessonNodeStatus.PERFECT) {
                dao.markRecommendationsCompletedForLesson(
                    lessonId = lesson.id,
                    completed = true,
                    updatedAtMillis = System.currentTimeMillis()
                )
            }

            val profile = uiState.value.profile
            val newWeekly = profile.weeklyXp + earnedXp
            val newTier = LeagueTier.forWeeklyXp(newWeekly.toInt()).name
            persistProfile(
                profile.copy(
                    xp = profile.xp + earnedXp,
                    weeklyXp = newWeekly,
                    diamonds = profile.diamonds + earnedDiamonds,
                    leagueTier = newTier,
                    onboardingCompleted = true
                ),
                isNew = profile.createdAt == null && !profile.onboardingCompleted
            )
        }
    }

    fun skipInitialDiagnostic(
        displayName: String,
        grade: Int,
        trackId: String,
        selectedSubjects: List<String>,
        dailyGoalMinutes: Int,
        learningStyle: LearningStyle,
        parentPinEnabled: Boolean
    ) {
        viewModelScope.launch {
            prefs.setDiagnosticEntryStatus(DiagnosticEntryStatus.SKIPPED.name)
            val current = uiState.value.profile
            val isNew = current.createdAt == null && !current.onboardingCompleted
            persistProfile(
                current.copy(
                    displayName = displayName.trim().ifBlank { "دانش‌آموز دانایار" },
                    grade = grade.coerceIn(7, 12),
                    academicTrack = trackId,
                    selectedSubjects = selectedSubjects,
                    dailyGoalMinutes = dailyGoalMinutes.coerceIn(5, 300),
                    learningStyle = learningStyle.name,
                    parentPinEnabled = parentPinEnabled,
                    onboardingCompleted = true
                ),
                isNew = isNew
            )
        }
    }

    fun startDiagnosticSession(
        grade: Int,
        trackId: String,
        subjectIds: List<String>,
        mode: DiagnosticMode
    ) {
        val poolList = diagnosticRepo.getDiagnosticPool(grade, trackId, subjectIds)
        if (poolList.isEmpty()) {
            _userNotice.value = "سؤال تعیین سطح برای این پایه/رشته یافت نشد."
            return
        }
        val session = diagnosticRepo.createNewSession(grade, trackId, subjectIds, mode)
        _activeDiagnosticPool.value = poolList.associateBy { it.id }
        _activeDiagnosticSession.value = session
        viewModelScope.launch {
            prefs.setDiagnosticEntryStatus(DiagnosticEntryStatus.IN_PROGRESS.name)
        }
    }

    fun resumeDiagnosticSession(sessionId: String) {
        val paused = uiState.value.diagnostic.pausedSessions.firstOrNull { it.sessionId == sessionId } ?: return
        val poolMap = diagnosticRepo.getPoolMap(paused.grade, paused.trackId, paused.subjectIds)
        _activeDiagnosticPool.value = poolMap
        _activeDiagnosticSession.value = paused.copy(isPaused = false, updatedAtMillis = System.currentTimeMillis())
    }

    fun discardPausedDiagnosticSession(sessionId: String) {
        viewModelScope.launch {
            dao.deletePausedDiagnosticSession(sessionId)
            if (_activeDiagnosticSession.value?.sessionId == sessionId) {
                _activeDiagnosticSession.value = null
                _activeDiagnosticPool.value = emptyMap()
            }
        }
    }

    fun answerAndAdvanceDiagnostic(
        question: DiagnosticQuestion,
        rawAnswer: String,
        isSkipped: Boolean,
        elapsedSeconds: Int
    ) {
        val current = _activeDiagnosticSession.value ?: return
        val poolList = _activeDiagnosticPool.value.values.toList()
        val updated = AdaptiveDiagnosticEngine.submitAnswerAndAdvance(
            session = current.copy(elapsedSeconds = elapsedSeconds),
            pool = poolList,
            question = question,
            rawAnswer = rawAnswer,
            isSkipped = isSkipped
        )
        _activeDiagnosticSession.value = updated
    }

    fun navigateDiagnosticToIndex(
        targetIndex: Int,
        currentQuestion: DiagnosticQuestion?,
        draftAnswer: String,
        elapsedSeconds: Int
    ) {
        val current = _activeDiagnosticSession.value ?: return
        val withDraft = if (currentQuestion != null && draftAnswer.isNotBlank()) {
            AdaptiveDiagnosticEngine.saveCurrentDraftAnswerOnly(
                session = current.copy(elapsedSeconds = elapsedSeconds),
                question = currentQuestion,
                rawAnswer = draftAnswer,
                isSkipped = false
            )
        } else {
            current.copy(elapsedSeconds = elapsedSeconds)
        }
        val clamped = targetIndex.coerceIn(0, (withDraft.askedQuestionIds.size - 1).coerceAtLeast(0))
        _activeDiagnosticSession.value = withDraft.copy(
            currentIndex = clamped,
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    fun pauseDiagnosticSession(
        currentQuestion: DiagnosticQuestion?,
        draftAnswer: String,
        elapsedSeconds: Int
    ) {
        val current = _activeDiagnosticSession.value ?: return
        val withDraft = if (currentQuestion != null && draftAnswer.isNotBlank()) {
            AdaptiveDiagnosticEngine.saveCurrentDraftAnswerOnly(
                session = current.copy(elapsedSeconds = elapsedSeconds, isPaused = true),
                question = currentQuestion,
                rawAnswer = draftAnswer,
                isSkipped = false
            )
        } else {
            current.copy(elapsedSeconds = elapsedSeconds, isPaused = true, updatedAtMillis = System.currentTimeMillis())
        }
        viewModelScope.launch {
            dao.upsertPausedDiagnosticSession(
                PausedDiagnosticSessionEntity(
                    sessionId = withDraft.sessionId,
                    grade = withDraft.grade,
                    trackId = withDraft.trackId,
                    mode = withDraft.mode,
                    subjectIdsCsv = withDraft.subjectIds.joinToString(","),
                    titleFa = withDraft.titleFa,
                    sessionJson = diagnosticRepo.encodeSession(withDraft),
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            prefs.setDiagnosticEntryStatus(DiagnosticEntryStatus.IN_PROGRESS.name)
            _activeDiagnosticSession.value = null
            _activeDiagnosticPool.value = emptyMap()
            _userNotice.value = "آزمون تعیین سطح ذخیره شد؛ هر زمان آماده بودید از همان سؤال ادامه دهید."
        }
    }

    fun exitDiagnosticWithoutSaving() {
        _activeDiagnosticSession.value = null
        _activeDiagnosticPool.value = emptyMap()
    }

    fun submitDiagnosticSession(
        currentQuestion: DiagnosticQuestion?,
        draftAnswer: String,
        elapsedSeconds: Int,
        onReportReady: (DiagnosticReport) -> Unit = {}
    ) {
        val current = _activeDiagnosticSession.value ?: return
        val poolMap = _activeDiagnosticPool.value
        val finalizedSession = if (currentQuestion != null) {
            val existing = current.responses.firstOrNull { it.questionId == currentQuestion.id }
            if (draftAnswer.isNotBlank()) {
                AdaptiveDiagnosticEngine.saveCurrentDraftAnswerOnly(
                    session = current.copy(elapsedSeconds = elapsedSeconds, isCompleted = true, isPaused = false),
                    question = currentQuestion,
                    rawAnswer = draftAnswer,
                    isSkipped = false
                )
            } else if (existing == null) {
                AdaptiveDiagnosticEngine.saveCurrentDraftAnswerOnly(
                    session = current.copy(elapsedSeconds = elapsedSeconds, isCompleted = true, isPaused = false),
                    question = currentQuestion,
                    rawAnswer = "",
                    isSkipped = true
                )
            } else {
                current.copy(elapsedSeconds = elapsedSeconds, isCompleted = true, isPaused = false)
            }
        } else {
            current.copy(elapsedSeconds = elapsedSeconds, isCompleted = true, isPaused = false)
        }

        val curriculumSubjects = curriculumRepo.getSubjectsForGradeAndTrack(
            finalizedSession.grade,
            finalizedSession.trackId
        )
        val report = AdaptiveDiagnosticEngine.buildDiagnosticReport(
            session = finalizedSession,
            questionLookup = poolMap,
            curriculumSubjects = curriculumSubjects
        )

        _selectedReportId.value = report.attemptId
        _activeDiagnosticSession.value = null
        _activeDiagnosticPool.value = emptyMap()

        viewModelScope.launch {
            dao.deletePausedDiagnosticSession(finalizedSession.sessionId)
            dao.insertDiagnosticAttempt(
                DiagnosticAttemptEntity(
                    attemptId = report.attemptId,
                    mode = report.mode,
                    grade = report.grade,
                    trackId = report.trackId,
                    subjectIdsCsv = report.subjectIds.joinToString(","),
                    titleFa = report.titleFa,
                    scorePercent = report.scorePercent,
                    totalQuestions = report.totalQuestions,
                    correctCount = report.correctCount,
                    incorrectCount = report.incorrectCount,
                    unansweredCount = report.unansweredCount,
                    durationSeconds = report.durationSeconds,
                    masteryLevel = report.masteryLevel,
                    reportJson = diagnosticRepo.encodeReport(report),
                    createdAtMillis = report.createdAtMillis
                )
            )
            val recEntities = report.recommendations.map { rec ->
                DiagnosticRecommendationEntity(
                    id = rec.id,
                    attemptId = rec.attemptId,
                    subjectId = rec.subjectId,
                    chapterId = rec.chapterId,
                    lessonId = rec.lessonId,
                    topicFa = rec.topicFa,
                    classification = rec.classification,
                    priority = rec.priority,
                    actionType = rec.actionType,
                    reasonFa = rec.reasonFa,
                    completed = rec.completed,
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
            if (recEntities.isNotEmpty()) {
                dao.upsertDiagnosticRecommendations(recEntities)
            }
            prefs.setDiagnosticEntryStatus(DiagnosticEntryStatus.COMPLETED.name)

            val examAttemptDoc = ExamAttemptDoc(
                userId = currentUserId ?: "local_guest",
                examId = report.attemptId,
                examTitle = report.titleFa,
                examType = com.example.domain.model.ExamType.DIAGNOSTIC.name,
                subjectId = report.subjectIds.firstOrNull() ?: "general",
                grade = report.grade.toLong(),
                scorePercent = report.scorePercent.toLong(),
                correctCount = report.correctCount.toLong(),
                totalQuestions = report.totalQuestions.toLong(),
                durationSeconds = report.durationSeconds.toLong(),
                weakTopics = report.weaknesses.take(15)
            )
            if (!currentUserId.isNullOrBlank() && firestoreRepo != null) {
                firestoreRepo.recordExamAttempt(examAttemptDoc)
            } else {
                dao.insertExamAttempt(
                    LocalExamAttemptEntity(
                        attemptId = report.attemptId,
                        examId = report.attemptId,
                        examTitle = report.titleFa,
                        examType = com.example.domain.model.ExamType.DIAGNOSTIC.name,
                        subjectId = report.subjectIds.firstOrNull() ?: "general",
                        grade = report.grade,
                        scorePercent = report.scorePercent,
                        correctCount = report.correctCount,
                        totalQuestions = report.totalQuestions,
                        durationSeconds = report.durationSeconds,
                        weakTopicsCsv = report.weaknesses.joinToString("|"),
                        createdAtMillis = report.createdAtMillis
                    )
                )
            }

            val profile = uiState.value.profile
            val bonusXp = 30L + (report.correctCount * 8L)
            persistProfile(
                profile.copy(
                    xp = profile.xp + bonusXp,
                    weeklyXp = profile.weeklyXp + bonusXp,
                    leagueTier = LeagueTier.forWeeklyXp((profile.weeklyXp + bonusXp).toInt()).name,
                    onboardingCompleted = true
                ),
                isNew = profile.createdAt == null && !profile.onboardingCompleted
            )
            onReportReady(report)
        }
    }

    fun selectDiagnosticReport(attemptId: String) {
        _selectedReportId.value = attemptId
    }

    fun toggleOfflineLessonDownload(lesson: Lesson) {
        viewModelScope.launch {
            val existing = uiState.value.downloadedLessons[lesson.id]
            if (existing != null) {
                dao.removeDownloadedLesson(lesson.id)
                _userNotice.value = "درس «${lesson.titleFa}» از حافظه آفلاین حذف شد."
            } else {
                val summary = lesson.explanationParagraphs.joinToString("\n") +
                    "\n\nخلاصه مرور:\n" + lesson.revisionSummary
                dao.insertDownloadedLesson(
                    DownloadedLessonEntity(
                        lessonId = lesson.id,
                        subjectId = lesson.subjectId,
                        titleFa = lesson.titleFa,
                        cachedContentSummary = summary,
                        downloadedAtMillis = System.currentTimeMillis()
                    )
                )
                _userNotice.value = "درس «${lesson.titleFa}» برای مطالعه آفلاین ذخیره شد."
            }
        }
    }

    fun removeOfflineLessonById(lessonId: String) {
        viewModelScope.launch {
            dao.removeDownloadedLesson(lessonId)
            _userNotice.value = "محتوای آفلاین حذف شد."
        }
    }

    fun askAiTutor(
        question: String,
        subjectId: String? = null,
        requestSimilarPractice: Boolean = false
    ) {
        val state = uiState.value
        if (question.isBlank()) return
        if (state.remainingAiQuestions <= 0) {
            _aiUiState.value = AiUiState.Error(
                "سقف پرسش روزانه معلم هوشمند تکمیل شده است. می‌توانید با اشتراک دانایار VIP سهمیه خود را افزایش دهید."
            )
            return
        }

        val cleanQuestion = question.trim()
        val userMsg = AiChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = cleanQuestion
        )
        _aiChatHistory.value = _aiChatHistory.value + userMsg
        _aiUiState.value = AiUiState.Loading

        viewModelScope.launch {
            try {
                val passages = curriculumRepo.retrieveGroundedPassages(
                    query = cleanQuestion,
                    grade = state.profile.grade,
                    subjectId = subjectId ?: state.profile.selectedSubjects.firstOrNull()
                )
                var finalAnswer = ""
                var grounded = passages.isNotEmpty()
                var citation = ""

                aiRepo.streamGroundedExplanation(
                    question = cleanQuestion,
                    grade = state.profile.grade,
                    passages = passages,
                    history = aiConversationContents.toList(),
                    requestSimilarPractice = requestSimilarPractice
                ).collect { chunk ->
                    finalAnswer = chunk.accumulatedText
                    grounded = chunk.isSourceGrounded
                    citation = chunk.sourceCitationSummary
                    if (!chunk.isComplete) {
                        _aiUiState.value = AiUiState.Streaming(
                            question = cleanQuestion,
                            text = chunk.accumulatedText,
                            isGrounded = chunk.isSourceGrounded,
                            citation = chunk.sourceCitationSummary
                        )
                    }
                }

                aiConversationContents.add(content("user") { text(cleanQuestion) })
                aiConversationContents.add(content("model") { text(finalAnswer) })

                val botMsg = AiChatMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = finalAnswer,
                    isGrounded = grounded,
                    sourceCitation = citation
                )
                _aiChatHistory.value = _aiChatHistory.value + botMsg
                _aiUiState.value = AiUiState.Success(
                    question = cleanQuestion,
                    text = finalAnswer,
                    isGrounded = grounded,
                    citation = citation
                )

                // Increment usage counter
                val profile = uiState.value.profile
                persistProfile(
                    profile.copy(dailyAiQuestionsUsed = profile.dailyAiQuestionsUsed + 1),
                    isNew = false
                )

                if (!currentUserId.isNullOrBlank() && firestoreRepo != null) {
                    firestoreRepo.saveAiTutorSession(
                        AiTutorSessionDoc(
                            userId = currentUserId,
                            subjectId = subjectId ?: "general",
                            grade = profile.grade.toLong(),
                            questionText = cleanQuestion,
                            answerSummary = finalAnswer,
                            sourceVerified = grounded,
                            sourceReference = citation,
                            inputMode = "TEXT"
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Tutor failed", e)
                _aiUiState.value = AiUiState.Error(
                    "معلم دانا پاسخ نداد. اینترنت یا فیلترشکن را بررسی کنید و دوباره بپرسید.\n(${e.cause?.message ?: e.localizedMessage})"
                )
            }
        }
    }

    fun solveQuestionFromPhoto(
        bitmap: Bitmap,
        subjectTitle: String,
        studentNote: String
    ) {
        val state = uiState.value
        if (state.remainingAiQuestions <= 0) {
            _aiUiState.value = AiUiState.Error(
                "سقف پرسش روزانه معلم هوشمند تکمیل شده است."
            )
            return
        }
        _aiUiState.value = AiUiState.Loading
        viewModelScope.launch {
            try {
                val result = aiRepo.analyzeQuestionPhoto(
                    bitmap = bitmap,
                    grade = state.profile.grade,
                    subjectTitle = subjectTitle,
                    studentNote = studentNote
                )
                val qLabel = "تصویر سؤال ($subjectTitle)${if (studentNote.isNotBlank()) " — $studentNote" else ""}"
                _aiChatHistory.value = _aiChatHistory.value +
                    AiChatMessage(UUID.randomUUID().toString(), true, qLabel) +
                    AiChatMessage(
                        UUID.randomUUID().toString(),
                        false,
                        result.accumulatedText,
                        isGrounded = false,
                        sourceCitation = result.sourceCitationSummary
                    )
                _aiUiState.value = AiUiState.Success(
                    question = qLabel,
                    text = result.accumulatedText,
                    isGrounded = false,
                    citation = result.sourceCitationSummary
                )
                val profile = uiState.value.profile
                persistProfile(
                    profile.copy(dailyAiQuestionsUsed = profile.dailyAiQuestionsUsed + 1),
                    isNew = false
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Camera solver failed", e)
                _aiUiState.value = AiUiState.Error(
                    e.localizedMessage ?: "تحلیل تصویر انجام نشد. لطفاً دوباره تلاش کنید."
                )
            }
        }
    }

    fun submitExamAttempt(
        exam: ExamDefinition,
        answers: Map<Int, String>,
        durationSeconds: Int
    ) {
        viewModelScope.launch {
            var correctCount = 0
            val weakTopics = mutableListOf<String>()
            exam.questions.forEachIndexed { index, ex ->
                val userAns = answers[index].orEmpty().trim()
                val matched = userAns.equals(ex.correctAnswer.trim(), ignoreCase = true) ||
                    ex.acceptableAnswers.any { it.equals(userAns, ignoreCase = true) } ||
                    com.example.core.MathExpressionValidator.isAnswerEquivalent(userAns, ex.correctAnswer)
                if (matched) {
                    correctCount++
                } else {
                    weakTopics.add(ex.sourceReference.take(60))
                }
            }
            val total = exam.questions.size.coerceAtLeast(1)
            val percent = ((correctCount * 100) / total).coerceIn(0, 100)
            val distinctWeak = weakTopics.distinct().take(10)

            _latestExamOutcome.value = LatestExamOutcome(
                examId = exam.id,
                examTitle = exam.titleFa,
                scorePercent = percent,
                correctCount = correctCount,
                totalQuestions = total,
                durationSeconds = durationSeconds,
                weakTopics = distinctWeak
            )

            if (!currentUserId.isNullOrBlank() && firestoreRepo != null) {
                firestoreRepo.recordExamAttempt(
                    ExamAttemptDoc(
                        userId = currentUserId,
                        examId = exam.id,
                        examTitle = exam.titleFa,
                        examType = exam.examType.name,
                        subjectId = exam.subjectId,
                        grade = exam.grade.toLong(),
                        scorePercent = percent.toLong(),
                        correctCount = correctCount.toLong(),
                        totalQuestions = total.toLong(),
                        durationSeconds = durationSeconds.toLong(),
                        weakTopics = distinctWeak
                    )
                )
            } else {
                dao.insertExamAttempt(
                    LocalExamAttemptEntity(
                        attemptId = UUID.randomUUID().toString(),
                        examId = exam.id,
                        examTitle = exam.titleFa,
                        examType = exam.examType.name,
                        subjectId = exam.subjectId,
                        grade = exam.grade,
                        scorePercent = percent,
                        correctCount = correctCount,
                        totalQuestions = total,
                        durationSeconds = durationSeconds,
                        weakTopicsCsv = distinctWeak.joinToString("|"),
                        createdAtMillis = System.currentTimeMillis()
                    )
                )
            }

            val profile = uiState.value.profile
            val bonusXp = 25L + (correctCount * 10L)
            persistProfile(
                profile.copy(
                    xp = profile.xp + bonusXp,
                    weeklyXp = profile.weeklyXp + bonusXp,
                    leagueTier = LeagueTier.forWeeklyXp((profile.weeklyXp + bonusXp).toInt()).name
                ),
                isNew = false
            )
        }
    }

    fun updateFlashcardConfidence(flashcardId: String, level: Int) {
        viewModelScope.launch {
            dao.upsertFlashcardMastery(
                FlashcardMasteryEntity(
                    flashcardId = flashcardId,
                    confidenceLevel = level.coerceIn(1, 3),
                    lastReviewedMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun claimMissionReward(mission: DailyMission) {
        if (mission.claimed || mission.currentProgress < mission.targetProgress) return
        viewModelScope.launch {
            _claimedMissions.value = _claimedMissions.value + mission.id
            val profile = uiState.value.profile
            persistProfile(
                profile.copy(
                    xp = profile.xp + mission.rewardXp,
                    weeklyXp = profile.weeklyXp + mission.rewardXp,
                    diamonds = profile.diamonds + mission.rewardDiamonds
                ),
                isNew = false
            )
            _userNotice.value = "پاداش مأموریت دریافت شد!"
        }
    }

    fun requestRewardedAdBonus(unlockType: RewardedUnlockType) {
        val state = uiState.value
        val canShow = adAdapter.canShowAd(
            placement = AdPlacement.MISSIONS_REWARDED,
            isVipUser = state.isVip,
            isLessonOrExamActive = false,
            dailyRewardsUsed = state.profile.dailyRewardedAdsUsed.toInt(),
            config = state.adConfig
        )
        if (!canShow) {
            _userNotice.value = "سقف روزانه تبلیغات جایزه‌دار تکمیل شده یا اشتراک VIP فعال است."
            return
        }
        if (!adAdapter.isSdkConfigured) {
            _userNotice.value =
                "لایه تبلیغات (${adAdapter.networkName}) آماده است؛ تا زمان اتصال شناسه شبکه تبلیغاتی ایرانی در پنل مدیریت، پاداش تبلیغاتی فعال نمی‌شود."
        }
    }

    fun startPaymentFlow(
        itemId: String,
        itemTitle: String,
        itemType: String,
        provider: PaymentProvider
    ) {
        val profile = uiState.value.profile
        if (false) { // Parent panel removed, so purchases are not blocked.
            _paymentState.value = PaymentGatewayState(
                itemId = itemId,
                itemTitle = itemTitle,
                itemType = itemType,
                provider = provider,
                verificationState = PaymentVerificationState.BLOCKED_BY_PARENT,
                detailMessage = "خریدهای درون‌برنامه‌ای در تنظیمات کنترل والدین مسدود شده است."
            )
            return
        }
        viewModelScope.launch {
            val recordId = UUID.randomUUID().toString()
            dao.insertPurchaseRecord(
                PurchaseRecordEntity(
                    recordId = recordId,
                    itemId = itemId,
                    itemTitle = itemTitle,
                    provider = provider.name,
                    verificationState = PaymentVerificationState.AWAITING_GATEWAY_CONFIRMATION.name,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
            _paymentState.value = PaymentGatewayState(
                itemId = itemId,
                itemTitle = itemTitle,
                itemType = itemType,
                provider = provider,
                verificationState = PaymentVerificationState.AWAITING_GATEWAY_CONFIRMATION,
                detailMessage = "درخواست پرداخت به ${provider.titleFa} آماده است. فعال‌سازی اشتراک تنها پس از دریافت تأییدیه معتبر از سرور و درگاه پرداخت انجام می‌شود (پرداخت شبیه‌سازی‌شده فعال نیست)."
            )
        }
    }

    fun requestRestorePurchases() {
        _paymentState.value = PaymentGatewayState(
            itemId = "restore",
            itemTitle = "بازیابی خریدهای پیشین",
            itemType = "RESTORE",
            provider = PaymentProvider.CAFE_BAZAAR,
            verificationState = PaymentVerificationState.RESTORE_CHECK_PENDING,
            detailMessage = "درخواست بررسی رسیدهای خرید ثبت شد؛ اتصال به سرور تأیید خرید بازار/مایکت پس از انتشار بسته الزامی است."
        )
    }

    fun verifyParentPin(enteredPin: String): Boolean {
        val saved = uiState.value.settings.parentPinCode
        // First visit: the entered 4-digit code becomes the parent PIN.
        if (saved.isEmpty() && enteredPin.length == 4 && enteredPin.all { it.isDigit() }) {
            viewModelScope.launch { prefs.setParentPin(enteredPin) }
            _parentUnlocked.value = true
            return true
        }
        val ok = saved.isNotEmpty() && enteredPin == saved
        _parentUnlocked.value = ok
        return ok
    }

    fun lockParentDashboard() {
        _parentUnlocked.value = false
    }

    fun updateParentControls(
        dailyLimitMinutes: Int,
        spendingBlocked: Boolean,
        notificationsEnabled: Boolean
    ) {
        viewModelScope.launch {
            prefs.setParentNotificationsEnabled(notificationsEnabled)
            val profile = uiState.value.profile
            persistProfile(
                profile.copy(
                    parentDailyLimitMinutes = dailyLimitMinutes.toLong().coerceIn(15L, 480L),
                    parentSpendingBlocked = spendingBlocked
                ),
                isNew = false
            )
            _userNotice.value = "تنظیمات کنترل والدین ذخیره شد."
        }
    }

    fun createTeacherClassroom(title: String, grade: Int, subjectId: String) {
        if (currentUserId.isNullOrBlank() || firestoreRepo == null) {
            _userNotice.value = "برای ایجاد کلاس درسی ابری، لطفاً با حساب گوگل وارد شوید."
            return
        }
        viewModelScope.launch {
            val res = firestoreRepo.createClassroom(
                teacherName = uiState.value.profile.displayName,
                title = title,
                grade = grade,
                subjectId = subjectId
            )
            res.onSuccess { code ->
                _userNotice.value = "کلاس با کد دعوت $code ایجاد شد."
            }.onFailure { e ->
                _syncError.value = e.localizedMessage ?: "خطا در ایجاد کلاس"
            }
        }
    }

    fun addAssignmentToClassroom(classroomId: String) {
        if (currentUserId.isNullOrBlank() || firestoreRepo == null) return
        viewModelScope.launch {
            firestoreRepo.incrementAssignmentCount(classroomId)
                .onSuccess { _userNotice.value = "تکلیف جدید برای کلاس ثبت شد." }
                .onFailure { e -> _syncError.value = e.localizedMessage ?: "خطا در ثبت تکلیف" }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefs.setThemeMode(mode) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setSoundEffectsEnabled(enabled) }
    }

    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setStudyRemindersEnabled(enabled) }
    }

    fun markAllNotificationsRead() {
        _notifications.value = _notifications.value.map { it.copy(unread = false) }
    }

    private data class LocalDataBundle(
        val downloaded: Map<String, DownloadedLessonEntity>,
        val flashcards: Map<String, FlashcardMasteryEntity>,
        val purchases: List<PurchaseRecordEntity>,
        val settings: AppSettingsState
    )

    private data class MetaBundle(
        val isOnline: Boolean,
        val syncError: String?,
        val userNotice: String?,
        val claimedMissions: Set<String>,
        val notifications: List<DanayarNotification>
    )

    private data class DiagnosticPersistBundle(
        val pausedSessions: List<AdaptiveSessionSnapshot>,
        val reports: List<DiagnosticReport>,
        val persistedRecommendations: List<DiagnosticRecommendationEntity>,
        val activeSession: AdaptiveSessionSnapshot?,
        val activePool: Map<String, DiagnosticQuestion>,
        val selectedReportId: String?
    )

    private fun buildMissions(
        completedLessons: Int,
        examsTaken: Int,
        aiAsked: Int,
        claimedIds: Set<String>
    ): List<DailyMission> = listOf(
        DailyMission(
            id = "m_lesson_1",
            titleFa = "تکمیل ۱ درس از مسیر یادگیری",
            currentProgress = completedLessons.coerceAtMost(1),
            targetProgress = 1,
            rewardXp = 30,
            rewardDiamonds = 10,
            claimed = "m_lesson_1" in claimedIds
        ),
        DailyMission(
            id = "m_ai_1",
            titleFa = "پرسش یک مفهوم درسی از معلم هوشمند دانا",
            currentProgress = aiAsked.coerceAtMost(1),
            targetProgress = 1,
            rewardXp = 20,
            rewardDiamonds = 5,
            claimed = "m_ai_1" in claimedIds
        ),
        DailyMission(
            id = "m_exam_1",
            titleFa = "شرکت در ۱ آزمون مرکز سنجش",
            currentProgress = examsTaken.coerceAtMost(1),
            targetProgress = 1,
            rewardXp = 50,
            rewardDiamonds = 15,
            claimed = "m_exam_1" in claimedIds
        )
    )

    private fun buildBadges(
        xp: Int,
        streak: Int,
        completedLessons: Int,
        perfectLessons: Int,
        examsTaken: Int
    ): List<AchievementBadge> = listOf(
        AchievementBadge(
            id = "b_first_step",
            titleFa = "شروع هوشمندانه",
            descriptionFa = "تکمیل اولین درس رسمی در دانایار",
            tierColorHex = 0xFF38B982,
            unlocked = completedLessons >= 1,
            progressLabel = "${completedLessons.coerceAtMost(1)} از ۱"
        ),
        AchievementBadge(
            id = "b_perfect",
            titleFa = "دقت صددرصدی",
            descriptionFa = "کسب نمره کامل در یک درس بدون خطا",
            tierColorHex = 0xFFFFA94D,
            unlocked = perfectLessons >= 1,
            progressLabel = "${perfectLessons.coerceAtMost(1)} از ۱"
        ),
        AchievementBadge(
            id = "b_streak_3",
            titleFa = "پشتکار سه‌روزه",
            descriptionFa = "حفظ زنجیره مطالعه برای ۳ روز متوالی",
            tierColorHex = 0xFF35C8E8,
            unlocked = streak >= 3,
            progressLabel = "${streak.coerceAtMost(3)} از ۳"
        ),
        AchievementBadge(
            id = "b_exam_hero",
            titleFa = "قهرمان آزمون",
            descriptionFa = "ثبت اولین کارنامه تحلیلی در مرکز آزمون",
            tierColorHex = 0xFF2878C7,
            unlocked = examsTaken >= 1,
            progressLabel = "${examsTaken.coerceAtMost(1)} از ۱"
        ),
        AchievementBadge(
            id = "b_xp_500",
            titleFa = "جستجوگر دانش",
            descriptionFa = "کسب ۵۰۰ امتیاز تجربه در لیگ هفتگی",
            tierColorHex = 0xFF77C9F2,
            unlocked = xp >= 500,
            progressLabel = "${xp.coerceAtMost(500)} از ۵۰۰"
        )
    )

    private fun buildLeaderboard(profile: StudentProfile): List<LeaderboardEntry> {
        val peers = listOf(
            LeaderboardEntry(1, "امیرحسین رضایی", "پایه دهم", 420),
            LeaderboardEntry(2, "نازنین کریمی", "پایه یازدهم", 350),
            LeaderboardEntry(3, profile.displayName, "پایه ${profile.grade}", profile.weeklyXp.toInt(), isCurrentUser = true),
            LeaderboardEntry(4, "پویا حسینی", "پایه نهم", 190),
            LeaderboardEntry(5, "فاطمه زارعی", "پایه دهم", 145)
        ).sortedByDescending { it.weeklyXp }
        return peers.mapIndexed { idx, entry -> entry.copy(rank = idx + 1) }
    }

    private fun defaultNotifications(): List<DanayarNotification> = listOf(
        DanayarNotification(
            id = "n1",
            titleFa = "به‌روزرسانی منابع کتاب درسی ۱۴۰۳–۱۴۰۴",
            bodyFa = "فصل‌های آغازین ریاضی، فیزیک، شیمی و زیست‌شناسی با ارجاع صفحه از chap.sch.ir افزوده شدند.",
            timeLabelFa = "امروز",
            category = "منابع درسی"
        ),
        DanayarNotification(
            id = "n2",
            titleFa = "یادآور مأموریت روزانه دانا",
            bodyFa = "با تکمیل یک درس امروز، زنجیره مطالعه و امتیاز لیگ هفتگی خود را حفظ کنید.",
            timeLabelFa = "۲ ساعت پیش",
            category = "یادآور مطالعه"
        )
    )
}

private fun GuestProfileEntity.toDomain(): StudentProfile = StudentProfile(
    id = id,
    userId = id,
    displayName = displayName,
    grade = grade,
    academicTrack = academicTrack,
    selectedSubjects = selectedSubjectsCsv.split(",").filter { it.isNotBlank() },
    dailyGoalMinutes = dailyGoalMinutes,
    learningStyle = learningStyle,
    xp = xp,
    streakDays = streakDays,
    diamonds = diamonds,
    leagueTier = LeagueTier.forWeeklyXp(weeklyXp.toInt()).name,
    weeklyXp = weeklyXp,
    dailyAiQuestionsUsed = dailyAiQuestionsUsed,
    dailyRewardedAdsUsed = dailyRewardedAdsUsed,
    onboardingCompleted = onboardingCompleted
)

private fun StudentProfile.toEntity(): GuestProfileEntity = GuestProfileEntity(
    id = "local_guest",
    displayName = displayName,
    grade = grade,
    academicTrack = academicTrack,
    selectedSubjectsCsv = selectedSubjects.joinToString(","),
    dailyGoalMinutes = dailyGoalMinutes,
    learningStyle = learningStyle,
    xp = xp,
    streakDays = streakDays,
    diamonds = diamonds,
    weeklyXp = weeklyXp,
    dailyAiQuestionsUsed = dailyAiQuestionsUsed,
    dailyRewardedAdsUsed = dailyRewardedAdsUsed,
    onboardingCompleted = onboardingCompleted,
    updatedAtMillis = System.currentTimeMillis()
)

private fun LocalLessonProgressEntity.toDomain(): LessonProgressDoc = LessonProgressDoc(
    id = lessonId,
    userId = "local_guest",
    lessonId = lessonId,
    subjectId = subjectId,
    chapterId = chapterId,
    status = status,
    bestScorePercent = bestScorePercent.toLong(),
    xpEarned = xpEarned.toLong(),
    mistakesCount = mistakesCount.toLong()
)

private fun LocalExamAttemptEntity.toDomain(): ExamAttemptDoc = ExamAttemptDoc(
    id = attemptId,
    userId = "local_guest",
    examId = examId,
    examTitle = examTitle,
    examType = examType,
    subjectId = subjectId,
    grade = grade.toLong(),
    scorePercent = scorePercent.toLong(),
    correctCount = correctCount.toLong(),
    totalQuestions = totalQuestions.toLong(),
    durationSeconds = durationSeconds.toLong(),
    weakTopics = weakTopicsCsv.split("|").filter { it.isNotBlank() }
)
