package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.BazaarBilling
import com.example.domain.model.ExamType
import com.example.core.PaymentProvider
import com.example.core.configureAppCheck
import com.example.data.local.DanayarDatabase
import com.example.data.local.DiagnosticRepository
import com.example.data.local.PreferencesManager
import com.example.data.local.TextbookCurriculumRepository
import com.example.data.local.ThemeMode
import com.example.data.remote.DanayarAiRepository
import com.example.data.remote.DanayarFirestoreRepository
import com.example.domain.assessment.DiagnosticMode
import com.example.domain.model.AcademicTrack
import com.example.domain.model.LearningStyle
import com.example.navigation.DanayarRoutes
import com.example.ui.components.DanayarBottomBar
import com.example.ui.screens.AcademicTrackSelectionScreen
import com.example.ui.screens.AchievementsScreen
import com.example.ui.screens.AdaptiveDiagnosticScreen
import com.example.ui.screens.AiAnswerExplanationScreen
import com.example.ui.screens.AiTutorScreen
import com.example.ui.screens.CameraSolverScreen
import com.example.ui.screens.ChapterDetailScreen
import com.example.ui.screens.ChapterListScreen
import com.example.ui.screens.CoverageDashboardScreen
import com.example.ui.screens.DiagnosticHubScreen
import com.example.ui.screens.DiagnosticReportScreen
import com.example.ui.screens.EmptyAndErrorStateScreen
import com.example.ui.screens.ExamCenterScreen
import com.example.ui.screens.ExamInterfaceScreen
import com.example.ui.screens.ExamResultsScreen
import com.example.ui.screens.FamilyPlanScreen
import com.example.ui.screens.FlashcardsScreen
import com.example.ui.screens.GoogleAuthScreen
import com.example.ui.screens.GradeOverviewScreen
import com.example.ui.screens.GradeSelectionScreen
import com.example.ui.screens.GuestAccessScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.InteractiveExerciseScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.LearningPathScreen
import com.example.ui.screens.LessonDetailScreen
import com.example.ui.screens.LessonResultsScreen
import com.example.ui.screens.MissionsScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OfflineStateScreen
import com.example.ui.screens.PackageStoreScreen
import com.example.ui.screens.ParentDashboardScreen
import com.example.ui.screens.PaymentResultScreen
import com.example.ui.screens.VipLockedScreen
import com.example.ui.screens.PersonalizedPlanScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProgressAnalyticsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.SubjectOverviewScreen
import com.example.ui.screens.SubjectSelectionScreen
import com.example.ui.screens.TeacherClassroomScreen
import com.example.ui.screens.VipPlansScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.DanayarTheme
import com.example.ui.viewmodel.DanayarViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must initialize App Check before any Firebase AI Logic / Firestore calls
        configureAppCheck(this, intent)
        // Light status and navigation icons on the dark theme, whatever the system setting is.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        BazaarBilling.refresh(this)
        setContent {
            DanayarAppRoot()
        }
    }
}

@Composable
fun DanayarAppRoot() {
    val context = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val prefsManager = remember { PreferencesManager(context) }
    val settings by prefsManager.settingsFlow.collectAsStateWithLifecycle(
        initialValue = com.example.data.local.AppSettingsState()
    )

    val authInstance = remember { runCatching { Firebase.auth }.getOrNull() }
    val authUidFlow = remember(authInstance) {
        callbackFlow<String?> {
            if (authInstance == null) {
                trySend(null)
                close()
                return@callbackFlow
            }
            val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                trySend(firebaseAuth.currentUser?.uid)
            }
            authInstance.addAuthStateListener(listener)
            awaitClose { authInstance.removeAuthStateListener(listener) }
        }
    }
    val currentUid by authUidFlow.collectAsStateWithLifecycle(initialValue = authInstance?.currentUser?.uid)

    val curriculumRepo = remember(context) { TextbookCurriculumRepository(context) }
    LaunchedEffect(curriculumRepo) {
        curriculumRepo.warmUpAll()
    }
    val diagnosticRepo = remember(context, curriculumRepo) {
        DiagnosticRepository(context, curriculumRepo)
    }
    val aiRepo = remember { DanayarAiRepository() }
    val dao = remember { DanayarDatabase.getInstance(context).danayarDao() }
    val firestoreRepo = remember(currentUid) {
        if (!currentUid.isNullOrBlank()) DanayarFirestoreRepository(context) else null
    }

    val vm: DanayarViewModel = viewModel(
        key = currentUid ?: "guest",
        factory = viewModelFactory {
            initializer {
                DanayarViewModel(
                    appContext = context,
                    currentUserId = currentUid,
                    curriculumRepo = curriculumRepo,
                    diagnosticRepo = diagnosticRepo,
                    firestoreRepo = firestoreRepo,
                    aiRepo = aiRepo,
                    dao = dao,
                    prefs = prefsManager
                )
            }
        }
    )

    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val aiUiState by vm.aiUiState.collectAsStateWithLifecycle()
    val chatHistory by vm.aiChatHistory.collectAsStateWithLifecycle()
    val latestExamOutcome by vm.latestExamOutcome.collectAsStateWithLifecycle()
    val paymentState by vm.paymentState.collectAsStateWithLifecycle()
    val parentUnlocked by vm.parentUnlocked.collectAsStateWithLifecycle()

    DanayarTheme(darkTheme = true) {
        val navController = rememberNavController()
        val snackbarHostState = remember { SnackbarHostState() }
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route

        val topLevelRoutes = setOf(
            DanayarRoutes.HOME_DASHBOARD,
            DanayarRoutes.LEARNING_PATH,
            DanayarRoutes.AI_TUTOR,
            DanayarRoutes.EXAM_CENTER,
            DanayarRoutes.PROFILE
        )
        val showBottomBar = currentRoute in topLevelRoutes

        // Draft state during onboarding
        var draftName by remember { mutableStateOf("دانش‌آموز دانایار") }
        var draftGrade by remember { mutableIntStateOf(uiState.profile.grade) }
        var draftTrack by remember { mutableStateOf(AcademicTrack.fromId(uiState.profile.academicTrack)) }
        val draftSubjects = remember { mutableStateListOf<String>() }
        var draftDailyMinutes by remember { mutableIntStateOf(uiState.profile.dailyGoalMinutes) }
        var draftStyle by remember { mutableStateOf(LearningStyle.fromRaw(uiState.profile.learningStyle)) }
        var draftParentPin by remember { mutableStateOf(uiState.profile.parentPinEnabled) }
        var diagnosticCorrect by remember { mutableIntStateOf(2) }
        var diagnosticTotal by remember { mutableIntStateOf(3) }

        LaunchedEffect(uiState.userNotice, uiState.syncErrorMessage) {
            val msg = uiState.userNotice ?: uiState.syncErrorMessage
            if (!msg.isNullOrBlank()) {
                snackbarHostState.showSnackbar(msg)
                vm.clearNotices()
            }
        }

        val activeSubjects by produceState(
            initialValue = emptyList(),
            key1 = uiState.profile.grade,
            key2 = uiState.profile.academicTrack
        ) {
            value = withContext(Dispatchers.IO) {
                curriculumRepo.getSubjectsForGradeAndTrack(
                    uiState.profile.grade,
                    uiState.profile.academicTrack
                )
            }
        }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = if (showBottomBar) {
                androidx.compose.material3.ScaffoldDefaults.contentWindowInsets
            } else {
                WindowInsets(0, 0, 0, 0)
            },
            bottomBar = {
                if (showBottomBar) {
                    DanayarBottomBar(
                        currentRoute = currentRoute,
                        onNavigate = { targetRoute ->
                            navController.navigate(targetRoute) {
                                popUpTo(DanayarRoutes.HOME_DASHBOARD) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = DanayarRoutes.SPLASH,
                modifier = if (showBottomBar) Modifier.padding(innerPadding) else Modifier.fillMaxSize()
            ) {
                composable(DanayarRoutes.SPLASH) {
                    SplashScreen(
                        isAlreadySignedIn = !currentUid.isNullOrBlank(),
                        isGuestMode = settings.guestModeActive,
                        onNavigateHome = {
                            navController.navigate(DanayarRoutes.HOME_DASHBOARD) {
                                popUpTo(DanayarRoutes.SPLASH) { inclusive = true }
                            }
                        },
                        onNavigateWelcome = {
                            navController.navigate(DanayarRoutes.WELCOME) {
                                popUpTo(DanayarRoutes.SPLASH) { inclusive = true }
                            }
                        }
                    )
                }

                composable(DanayarRoutes.WELCOME) {
                    WelcomeScreen(
                        onGoLogin = { navController.navigate(DanayarRoutes.LOGIN) },
                        onGoRegister = { navController.navigate(DanayarRoutes.REGISTER) },
                        onGoGuest = { navController.navigate(DanayarRoutes.GUEST_ACCESS) }
                    )
                }

                composable(DanayarRoutes.REGISTER) {
                    GoogleAuthScreen(
                        isRegistration = true,
                        onBack = { navController.popBackStack() },
                        onAuthSuccess = {
                            navController.navigate(DanayarRoutes.GRADE_SELECTION) {
                                popUpTo(DanayarRoutes.WELCOME) { inclusive = false }
                            }
                        },
                        onSwitchToGuest = { navController.navigate(DanayarRoutes.GUEST_ACCESS) }
                    )
                }

                composable(DanayarRoutes.LOGIN) {
                    GoogleAuthScreen(
                        isRegistration = false,
                        onBack = { navController.popBackStack() },
                        onAuthSuccess = {
                            navController.navigate(DanayarRoutes.HOME_DASHBOARD) {
                                popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
                            }
                        },
                        onSwitchToGuest = { navController.navigate(DanayarRoutes.GUEST_ACCESS) }
                    )
                }

                composable(DanayarRoutes.GUEST_ACCESS) {
                    GuestAccessScreen(
                        initialName = uiState.profile.displayName,
                        onBack = { navController.popBackStack() },
                        onContinueAsGuest = { name ->
                            draftName = name
                            vm.enableGuestMode(name)
                            navController.navigate(DanayarRoutes.GRADE_SELECTION)
                        },
                        onUpgradeGoogle = { navController.navigate(DanayarRoutes.REGISTER) }
                    )
                }

                composable(DanayarRoutes.GRADE_SELECTION) {
                    GradeSelectionScreen(
                        selectedGrade = draftGrade,
                        onBack = { navController.popBackStack() },
                        onGradeSelected = { g ->
                            draftGrade = g
                            if (g <= 9) {
                                draftTrack = AcademicTrack.GENERAL
                                navController.navigate(DanayarRoutes.SUBJECT_SELECTION)
                            } else {
                                navController.navigate(DanayarRoutes.TRACK_SELECTION)
                            }
                        }
                    )
                }

                composable(DanayarRoutes.TRACK_SELECTION) {
                    AcademicTrackSelectionScreen(
                        grade = draftGrade,
                        initialTrackId = draftTrack.id,
                        onBack = { navController.popBackStack() },
                        onTrackSelected = { track ->
                            draftTrack = track
                            navController.navigate(DanayarRoutes.SUBJECT_SELECTION)
                        }
                    )
                }

                composable(DanayarRoutes.SUBJECT_SELECTION) {
                    val gradeSubjects = remember(draftGrade, draftTrack) {
                        curriculumRepo.getSubjectsForGradeAndTrack(draftGrade, draftTrack.id)
                    }
                    SubjectSelectionScreen(
                        subjects = gradeSubjects,
                        initialSelectedIds = draftSubjects.toList(),
                        initialDailyMinutes = draftDailyMinutes,
                        initialStyle = draftStyle,
                        initialParentPinEnabled = draftParentPin,
                        onBack = { navController.popBackStack() },
                        onStartLearningDirectly = { chosen, minutes, style, parentPin ->
                            draftSubjects.clear()
                            draftSubjects.addAll(chosen)
                            draftDailyMinutes = minutes
                            draftStyle = style
                            draftParentPin = parentPin
                            vm.skipInitialDiagnostic(
                                displayName = draftName,
                                grade = draftGrade,
                                trackId = draftTrack.id,
                                selectedSubjects = chosen,
                                dailyGoalMinutes = minutes,
                                learningStyle = style,
                                parentPinEnabled = parentPin
                            )
                            navController.navigate(DanayarRoutes.HOME_DASHBOARD) {
                                popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
                            }
                        },
                        onContinueToDiagnostic = { chosen, minutes, style, parentPin ->
                            draftSubjects.clear()
                            draftSubjects.addAll(chosen)
                            draftDailyMinutes = minutes
                            draftStyle = style
                            draftParentPin = parentPin
                            vm.saveOnboardingData(
                                displayName = draftName,
                                grade = draftGrade,
                                trackId = draftTrack.id,
                                selectedSubjects = chosen,
                                dailyGoalMinutes = minutes,
                                learningStyle = style,
                                parentPinEnabled = parentPin,
                                completed = false
                            )
                            vm.startDiagnosticSession(
                                grade = draftGrade,
                                trackId = draftTrack.id,
                                subjectIds = chosen,
                                mode = DiagnosticMode.COMPREHENSIVE_TRACK
                            )
                            navController.navigate(DanayarRoutes.DIAGNOSTIC)
                        }
                    )
                }

                composable(DanayarRoutes.DIAGNOSTIC) {
                    AdaptiveDiagnosticScreen(
                        session = uiState.diagnostic.activeSession,
                        questionPool = uiState.diagnostic.activeQuestionPool,
                        onAnswerAndAdvance = { q, ans, skipped, elapsed ->
                            vm.answerAndAdvanceDiagnostic(q, ans, skipped, elapsed)
                        },
                        onNavigateIndex = { targetIdx, q, draft, elapsed ->
                            vm.navigateDiagnosticToIndex(targetIdx, q, draft, elapsed)
                        },
                        onPauseAndSave = { q, draft, elapsed ->
                            vm.pauseDiagnosticSession(q, draft, elapsed)
                            if (uiState.profile.onboardingCompleted) {
                                navController.popBackStack()
                            } else {
                                vm.skipInitialDiagnostic(
                                    displayName = draftName,
                                    grade = draftGrade,
                                    trackId = draftTrack.id,
                                    selectedSubjects = draftSubjects.toList(),
                                    dailyGoalMinutes = draftDailyMinutes,
                                    learningStyle = draftStyle,
                                    parentPinEnabled = draftParentPin
                                )
                                navController.navigate(DanayarRoutes.HOME_DASHBOARD) {
                                    popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
                                }
                            }
                        },
                        onSubmitFinal = { q, draft, elapsed ->
                            vm.submitDiagnosticSession(
                                currentQuestion = q,
                                draftAnswer = draft,
                                elapsedSeconds = elapsed
                            ) {
                                navController.navigate(DanayarRoutes.DIAGNOSTIC_REPORT) {
                                    popUpTo(DanayarRoutes.DIAGNOSTIC) { inclusive = true }
                                }
                            }
                        },
                        onExitWithoutSaving = {
                            vm.exitDiagnosticWithoutSaving()
                            navController.popBackStack()
                        }
                    )
                }

                composable(DanayarRoutes.DIAGNOSTIC_HUB) {
                    DiagnosticHubScreen(
                        state = uiState,
                        allSubjects = curriculumRepo.getAllSubjects(),
                        questionCountForSubject = { grade, trackId, subjectId ->
                            diagnosticRepo.getDiagnosticQuestionCount(grade, trackId, subjectId)
                        },
                        onBack = { navController.popBackStack() },
                        onStartComprehensive = { grade, trackId, subjectIds ->
                            vm.startDiagnosticSession(
                                grade = grade,
                                trackId = trackId,
                                subjectIds = subjectIds,
                                mode = DiagnosticMode.COMPREHENSIVE_TRACK
                            )
                            navController.navigate(DanayarRoutes.DIAGNOSTIC)
                        },
                        onStartSubjectDiagnostic = { grade, trackId, subjectId ->
                            vm.startDiagnosticSession(
                                grade = grade,
                                trackId = trackId,
                                subjectIds = listOf(subjectId),
                                mode = DiagnosticMode.SUBJECT_DIAGNOSTIC
                            )
                            navController.navigate(DanayarRoutes.DIAGNOSTIC)
                        },
                        onResumePaused = { sessionId ->
                            vm.resumeDiagnosticSession(sessionId)
                            navController.navigate(DanayarRoutes.DIAGNOSTIC)
                        },
                        onDiscardPaused = { sessionId ->
                            vm.discardPausedDiagnosticSession(sessionId)
                        },
                        onOpenReport = { attemptId ->
                            vm.selectDiagnosticReport(attemptId)
                            navController.navigate(DanayarRoutes.DIAGNOSTIC_REPORT)
                        },
                        onOpenPersonalizedPlan = {
                            navController.navigate(DanayarRoutes.PERSONALIZED_PLAN)
                        }
                    )
                }

                composable(DanayarRoutes.DIAGNOSTIC_REPORT) {
                    DiagnosticReportScreen(
                        report = uiState.diagnostic.selectedReport,
                        state = uiState,
                        onBack = { navController.popBackStack() },
                        onOpenLesson = { lessonId ->
                            navController.navigate(DanayarRoutes.lessonDetail(lessonId))
                        },
                        onOpenExercises = { lessonId ->
                            navController.navigate(DanayarRoutes.interactiveExercise(lessonId))
                        },
                        onRetakeDiagnostic = { grade, trackId, subjectIds, mode ->
                            vm.startDiagnosticSession(
                                grade = grade,
                                trackId = trackId,
                                subjectIds = subjectIds,
                                mode = mode
                            )
                            navController.navigate(DanayarRoutes.DIAGNOSTIC) {
                                popUpTo(DanayarRoutes.DIAGNOSTIC_REPORT) { inclusive = true }
                            }
                        },
                        onOpenPersonalizedPlan = {
                            navController.navigate(DanayarRoutes.PERSONALIZED_PLAN)
                        }
                    )
                }

                composable(DanayarRoutes.PERSONALIZED_PLAN) {
                    PersonalizedPlanScreen(
                        studentName = uiState.profile.displayName.ifBlank { draftName },
                        grade = uiState.profile.grade.takeIf { it in 7..12 } ?: draftGrade,
                        dailyGoalMinutes = uiState.profile.dailyGoalMinutes.takeIf { it > 0 } ?: draftDailyMinutes,
                        planOverview = uiState.diagnostic.personalizedPlan,
                        diagnosticCorrect = diagnosticCorrect,
                        diagnosticTotal = diagnosticTotal,
                        onOpenLesson = { lessonId ->
                            navController.navigate(DanayarRoutes.lessonDetail(lessonId))
                        },
                        onOpenDiagnosticHub = {
                            navController.navigate(DanayarRoutes.DIAGNOSTIC_HUB)
                        },
                        onOpenDiagnosticReport = {
                            navController.navigate(DanayarRoutes.DIAGNOSTIC_REPORT)
                        },
                        onFinishOnboarding = {
                            if (!uiState.profile.onboardingCompleted) {
                                vm.saveOnboardingData(
                                    displayName = draftName,
                                    grade = draftGrade,
                                    trackId = draftTrack.id,
                                    selectedSubjects = draftSubjects.toList(),
                                    dailyGoalMinutes = draftDailyMinutes,
                                    learningStyle = draftStyle,
                                    parentPinEnabled = draftParentPin,
                                    completed = true
                                )
                            }
                            navController.navigate(DanayarRoutes.HOME_DASHBOARD) {
                                popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
                            }
                        }
                    )
                }

                composable(DanayarRoutes.HOME_DASHBOARD) {
                    HomeDashboardScreen(
                        state = uiState,
                        subjects = activeSubjects,
                        allLessons = curriculumRepo.getAllLessons(),
                        onNavigate = { route -> navController.navigate(route) }
                    )
                }

                composable(DanayarRoutes.LEARNING_PATH) {
                    LearningPathScreen(
                        state = uiState,
                        subjects = activeSubjects,
                        onOpenLesson = { lessonId -> navController.navigate(DanayarRoutes.lessonDetail(lessonId)) },
                        onOpenGradeOverview = { navController.navigate(DanayarRoutes.GRADE_OVERVIEW) }
                    )
                }

                composable(DanayarRoutes.GRADE_OVERVIEW) {
                    GradeOverviewScreen(
                        initialGrade = uiState.profile.grade,
                        allSubjects = curriculumRepo.getAllSubjects(),
                        onBack = { navController.popBackStack() },
                        onSelectSubject = { subjectId ->
                            navController.navigate(DanayarRoutes.subjectOverview(subjectId))
                        },
                        onSearch = { q, g, t -> curriculumRepo.searchCurriculum(q, g, t) },
                        onOpenChapter = { chapterId ->
                            navController.navigate(DanayarRoutes.chapterDetail(chapterId))
                        },
                        onOpenLesson = { lessonId ->
                            navController.navigate(DanayarRoutes.lessonDetail(lessonId))
                        },
                        onOpenCoverageDashboard = {
                            navController.navigate(DanayarRoutes.COVERAGE_DASHBOARD)
                        }
                    )
                }

                composable(
                    route = DanayarRoutes.SUBJECT_OVERVIEW,
                    arguments = listOf(navArgument("subjectId") { type = NavType.StringType })
                ) { entry ->
                    val subjectId = entry.arguments?.getString("subjectId").orEmpty()
                    SubjectOverviewScreen(
                        subject = curriculumRepo.getSubjectById(subjectId),
                        onBack = { navController.popBackStack() },
                        onOpenChapters = { id -> navController.navigate(DanayarRoutes.chapterList(id)) },
                        onOpenLesson = { lessonId -> navController.navigate(DanayarRoutes.lessonDetail(lessonId)) },
                        onOpenChapterDetail = { chapterId -> navController.navigate(DanayarRoutes.chapterDetail(chapterId)) }
                    )
                }

                composable(
                    route = DanayarRoutes.CHAPTER_LIST,
                    arguments = listOf(navArgument("subjectId") { type = NavType.StringType })
                ) { entry ->
                    val subjectId = entry.arguments?.getString("subjectId").orEmpty()
                    ChapterListScreen(
                        subject = curriculumRepo.getSubjectById(subjectId),
                        downloadedLessonIds = uiState.downloadedLessons.keys,
                        onBack = { navController.popBackStack() },
                        onOpenLesson = { lessonId -> navController.navigate(DanayarRoutes.lessonDetail(lessonId)) },
                        onToggleDownload = { lesson -> vm.toggleOfflineLessonDownload(lesson) },
                        onOpenChapterDetail = { chapterId -> navController.navigate(DanayarRoutes.chapterDetail(chapterId)) }
                    )
                }

                composable(
                    route = DanayarRoutes.CHAPTER_DETAIL,
                    arguments = listOf(navArgument("chapterId") { type = NavType.StringType })
                ) { entry ->
                    val chapterId = entry.arguments?.getString("chapterId").orEmpty()
                    val pair = curriculumRepo.getChapterById(chapterId)
                    ChapterDetailScreen(
                        subject = pair?.first,
                        chapter = pair?.second,
                        downloadedLessonIds = uiState.downloadedLessons.keys,
                        onBack = { navController.popBackStack() },
                        onOpenLesson = { lessonId -> navController.navigate(DanayarRoutes.lessonDetail(lessonId)) },
                        onToggleDownload = { lesson -> vm.toggleOfflineLessonDownload(lesson) },
                        onOpenChapterExam = { examId -> navController.navigate(DanayarRoutes.examInterface(examId)) }
                    )
                }

                composable(
                    route = DanayarRoutes.LESSON_DETAIL,
                    arguments = listOf(navArgument("lessonId") { type = NavType.StringType })
                ) { entry ->
                    val lessonId = entry.arguments?.getString("lessonId").orEmpty()
                    val lesson = curriculumRepo.getLessonById(lessonId)
                    val subject = lesson?.let { curriculumRepo.getSubjectById(it.subjectId) }
                    val chapter = lesson?.let { curriculumRepo.getChapterById(it.chapterId)?.second }
                    if (chapter != null && chapter.number > 1 && !uiState.isVip) {
                        VipLockedScreen(
                            onBack = { navController.popBackStack() },
                            onSeePlans = { navController.navigate(DanayarRoutes.VIP_PLANS) }
                        )
                        return@composable
                    }
                    LessonDetailScreen(
                        lesson = lesson,
                        subject = subject,
                        chapter = chapter,
                        isDownloaded = lessonId in uiState.downloadedLessons,
                        onBack = { navController.popBackStack() },
                        onToggleDownload = { l -> vm.toggleOfflineLessonDownload(l) },
                        onStartExercises = { id -> navController.navigate(DanayarRoutes.interactiveExercise(id)) },
                        onAskAiTutor = { navController.navigate(DanayarRoutes.AI_TUTOR) }
                    )
                }

                composable(
                    route = DanayarRoutes.INTERACTIVE_EXERCISE,
                    arguments = listOf(navArgument("lessonId") { type = NavType.StringType })
                ) { entry ->
                    val lessonId = entry.arguments?.getString("lessonId").orEmpty()
                    val chapterNumber = curriculumRepo.getLessonById(lessonId)
                        ?.let { curriculumRepo.getChapterById(it.chapterId)?.second?.number }
                    if (chapterNumber != null && chapterNumber > 1 && !uiState.isVip) {
                        VipLockedScreen(
                            onBack = { navController.popBackStack() },
                            onSeePlans = { navController.navigate(DanayarRoutes.VIP_PLANS) }
                        )
                        return@composable
                    }
                    InteractiveExerciseScreen(
                        lesson = curriculumRepo.getLessonById(lessonId),
                        onBack = { navController.popBackStack() },
                        onExerciseCompleted = { completedLesson, score, mistakes ->
                            vm.recordLessonCompletion(completedLesson, score, mistakes)
                            val xp = if (score == 100 && mistakes == 0) completedLesson.xpReward + 15 else completedLesson.xpReward
                            navController.navigate(
                                DanayarRoutes.lessonResults(completedLesson.id, score, xp, mistakes)
                            ) {
                                popUpTo(DanayarRoutes.interactiveExercise(completedLesson.id)) { inclusive = true }
                            }
                        }
                    )
                }

                composable(
                    route = DanayarRoutes.LESSON_RESULTS,
                    arguments = listOf(
                        navArgument("lessonId") { type = NavType.StringType },
                        navArgument("score") { type = NavType.IntType },
                        navArgument("xp") { type = NavType.IntType },
                        navArgument("mistakes") { type = NavType.IntType }
                    )
                ) { entry ->
                    val lessonId = entry.arguments?.getString("lessonId").orEmpty()
                    val score = entry.arguments?.getInt("score") ?: 0
                    val xp = entry.arguments?.getInt("xp") ?: 0
                    val mistakes = entry.arguments?.getInt("mistakes") ?: 0
                    val lesson = curriculumRepo.getLessonById(lessonId)
                    LessonResultsScreen(
                        lessonTitle = lesson?.titleFa ?: "درس تکمیل‌شده",
                        scorePercent = score,
                        xpEarned = xp,
                        mistakesCount = mistakes,
                        onContinuePath = {
                            navController.navigate(DanayarRoutes.LEARNING_PATH) {
                                popUpTo(DanayarRoutes.HOME_DASHBOARD) { inclusive = false }
                            }
                        },
                        onPracticeMore = {
                            navController.navigate(DanayarRoutes.interactiveExercise(lessonId)) {
                                popUpTo(DanayarRoutes.lessonDetail(lessonId)) { inclusive = false }
                            }
                        }
                    )
                }

                composable(DanayarRoutes.AI_TUTOR) {
                    AiTutorScreen(
                        state = uiState,
                        aiUiState = aiUiState,
                        chatHistory = chatHistory,
                        subjects = activeSubjects,
                        onSendQuestion = { q, subj, practice -> vm.askAiTutor(q, subj, practice) },
                        onOpenCameraSolver = { navController.navigate(DanayarRoutes.CAMERA_SOLVER) },
                        onOpenExplanation = { navController.navigate(DanayarRoutes.AI_EXPLANATION) },
                        onOpenVipPlans = { navController.navigate(DanayarRoutes.VIP_PLANS) }
                    )
                }

                composable(DanayarRoutes.CAMERA_SOLVER) {
                    CameraSolverScreen(
                        subjects = activeSubjects,
                        aiUiState = aiUiState,
                        onBack = { navController.popBackStack() },
                        onAnalyzePhoto = { bmp, subj, note -> vm.solveQuestionFromPhoto(bmp, subj, note) },
                        onOpenExplanation = { navController.navigate(DanayarRoutes.AI_EXPLANATION) }
                    )
                }

                composable(DanayarRoutes.AI_EXPLANATION) {
                    AiAnswerExplanationScreen(
                        aiUiState = aiUiState,
                        lastAnswer = chatHistory.lastOrNull { !it.isUser },
                        onBack = { navController.popBackStack() },
                        onAskFollowUp = {
                            navController.navigate(DanayarRoutes.AI_TUTOR) {
                                popUpTo(DanayarRoutes.AI_TUTOR) { inclusive = true }
                            }
                        }
                    )
                }

                composable(DanayarRoutes.EXAM_CENTER) {
                    ExamCenterScreen(
                        exams = curriculumRepo.getExams(),
                        state = uiState,
                        onStartExam = { examId -> navController.navigate(DanayarRoutes.examInterface(examId)) },
                        onViewLatestResult = { navController.navigate(DanayarRoutes.EXAM_RESULTS) },
                        onStartRandomPractice = { grade, trackId ->
                            val practiceExam = curriculumRepo.buildRandomPracticeExam(
                                grade = grade,
                                trackId = trackId,
                                count = 8
                            )
                            navController.navigate(DanayarRoutes.examInterface(practiceExam.id))
                        },
                        onOpenDiagnosticHub = {
                            navController.navigate(DanayarRoutes.DIAGNOSTIC_HUB)
                        }
                    )
                }

                composable(
                    route = DanayarRoutes.EXAM_INTERFACE,
                    arguments = listOf(navArgument("examId") { type = NavType.StringType })
                ) { entry ->
                    val examId = entry.arguments?.getString("examId").orEmpty()
                    val exam = curriculumRepo.getExamById(examId)
                    // Free: placement tests and chapter-1 exams. Everything else is VIP.
                    val firstQuestionId = exam?.questions?.firstOrNull()?.id
                    val chapterNumber = curriculumRepo.getAllSubjects()
                        .flatMap { it.chapters }
                        .firstOrNull { c -> c.lessons.any { l -> l.exercises.any { it.id == firstQuestionId } } }
                        ?.number
                    val isFree = exam == null || exam.examType == ExamType.DIAGNOSTIC ||
                        (exam.examType == ExamType.CHAPTER && chapterNumber == 1)
                    if (!isFree && !uiState.isVip) {
                        VipLockedScreen(
                            onBack = { navController.popBackStack() },
                            onSeePlans = { navController.navigate(DanayarRoutes.VIP_PLANS) }
                        )
                        return@composable
                    }
                    ExamInterfaceScreen(
                        exam = exam,
                        onBack = { navController.popBackStack() },
                        onSubmitExam = { exam, ans, duration ->
                            vm.submitExamAttempt(exam, ans, duration)
                            navController.navigate(DanayarRoutes.EXAM_RESULTS) {
                                popUpTo(DanayarRoutes.EXAM_CENTER) { inclusive = false }
                            }
                        }
                    )
                }

                composable(DanayarRoutes.EXAM_RESULTS) {
                    ExamResultsScreen(
                        outcome = latestExamOutcome,
                        onBackHome = {
                            navController.navigate(DanayarRoutes.HOME_DASHBOARD) {
                                popUpTo(DanayarRoutes.HOME_DASHBOARD) { inclusive = true }
                            }
                        },
                        onAskAiForWeakTopics = { prompt ->
                            vm.askAiTutor(prompt)
                            navController.navigate(DanayarRoutes.AI_TUTOR)
                        }
                    )
                }

                composable(DanayarRoutes.FLASHCARDS) {
                    FlashcardsScreen(
                        flashcards = curriculumRepo.getFlashcardsForSubject(null),
                        state = uiState,
                        onBack = { navController.popBackStack() },
                        onRateCard = { id, lvl -> vm.updateFlashcardConfidence(id, lvl) }
                    )
                }

                composable(DanayarRoutes.PROGRESS_ANALYTICS) {
                    ProgressAnalyticsScreen(
                        state = uiState,
                        subjects = activeSubjects,
                        onBack = { navController.popBackStack() },
                        onOpenDiagnosticHub = { navController.navigate(DanayarRoutes.DIAGNOSTIC_HUB) },
                        onOpenDiagnosticReport = { attemptId ->
                            vm.selectDiagnosticReport(attemptId)
                            navController.navigate(DanayarRoutes.DIAGNOSTIC_REPORT)
                        }
                    )
                }

                composable(DanayarRoutes.LEADERBOARD) {
                    LeaderboardScreen(
                        state = uiState,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(DanayarRoutes.MISSIONS) {
                    MissionsScreen(
                        state = uiState,
                        onBack = { navController.popBackStack() },
                        onClaimMission = { m -> vm.claimMissionReward(m) },
                        onRequestRewardedAd = { t -> vm.requestRewardedAdBonus(t) }
                    )
                }

                composable(DanayarRoutes.ACHIEVEMENTS) {
                    AchievementsScreen(
                        state = uiState,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(DanayarRoutes.PARENT_DASHBOARD) {
                    ParentDashboardScreen(
                        state = uiState,
                        parentUnlocked = parentUnlocked,
                        onVerifyPin = { pin -> vm.verifyParentPin(pin) },
                        onLockDashboard = { vm.lockParentDashboard() },
                        onSaveControls = { limit, blocked, notify ->
                            vm.updateParentControls(limit, blocked, notify)
                        },
                        onBack = { navController.popBackStack() },
                        onOpenDiagnosticReport = { attemptId ->
                            vm.selectDiagnosticReport(attemptId)
                            navController.navigate(DanayarRoutes.DIAGNOSTIC_REPORT)
                        }
                    )
                }

                composable(DanayarRoutes.TEACHER_CLASSROOM) {
                    TeacherClassroomScreen(
                        state = uiState,
                        subjects = activeSubjects,
                        onBack = { navController.popBackStack() },
                        onCreateClassroom = { title, grade, subjId ->
                            vm.createTeacherClassroom(title, grade, subjId)
                        },
                        onAddAssignment = { id -> vm.addAssignmentToClassroom(id) },
                        onGoGoogleLogin = { navController.navigate(DanayarRoutes.LOGIN) }
                    )
                }

                composable(DanayarRoutes.VIP_PLANS) {
                    VipPlansScreen(
                        state = uiState,
                        onBack = { navController.popBackStack() },
                        onStartPayment = { itemId, itemTitle, itemType, provider ->
                            vm.startPaymentFlow(itemId, itemTitle, itemType, provider)
                            if (itemType != "PACKAGE" && provider == PaymentProvider.CAFE_BAZAAR
                            ) {
                                BazaarBilling.subscribe(itemId)
                            }
                            navController.navigate(DanayarRoutes.PAYMENT_RESULT)
                        },
                        onOpenFamilyPlan = { navController.navigate(DanayarRoutes.FAMILY_PLAN) },
                        onOpenPackages = { navController.navigate(DanayarRoutes.PACKAGE_STORE) }
                    )
                }

                composable(DanayarRoutes.FAMILY_PLAN) {
                    FamilyPlanScreen(
                        onBack = { navController.popBackStack() },
                        onStartPayment = { itemId, itemTitle, itemType, provider ->
                            vm.startPaymentFlow(itemId, itemTitle, itemType, provider)
                            if (itemType != "PACKAGE" && provider == PaymentProvider.CAFE_BAZAAR
                            ) {
                                BazaarBilling.subscribe(itemId)
                            }
                            navController.navigate(DanayarRoutes.PAYMENT_RESULT)
                        }
                    )
                }

                composable(DanayarRoutes.PACKAGE_STORE) {
                    PackageStoreScreen(
                        state = uiState,
                        onBack = { navController.popBackStack() },
                        onStartPayment = { itemId, itemTitle, itemType, provider ->
                            vm.startPaymentFlow(itemId, itemTitle, itemType, provider)
                            if (itemType != "PACKAGE" && provider == PaymentProvider.CAFE_BAZAAR
                            ) {
                                BazaarBilling.subscribe(itemId)
                            }
                            navController.navigate(DanayarRoutes.PAYMENT_RESULT)
                        }
                    )
                }

                composable(DanayarRoutes.PAYMENT_RESULT) {
                    PaymentResultScreen(
                        paymentState = paymentState,
                        onBack = { navController.popBackStack() },
                        onRestorePurchases = { vm.requestRestorePurchases() }
                    )
                }

                composable(DanayarRoutes.PROFILE) {
                    ProfileScreen(
                        state = uiState,
                        onNavigate = { route -> navController.navigate(route) }
                    )
                }

                composable(DanayarRoutes.SETTINGS) {
                    SettingsScreen(
                        state = uiState,
                        onBack = { navController.popBackStack() },
                        onSetThemeMode = { m -> vm.setThemeMode(m) },
                        onSetSoundEnabled = { e -> vm.setSoundEnabled(e) },
                        onSetRemindersEnabled = { e -> vm.setRemindersEnabled(e) },
                        onChangeGradeTrack = { navController.navigate(DanayarRoutes.GRADE_SELECTION) }
                    )
                }

                composable(DanayarRoutes.NOTIFICATIONS) {
                    NotificationsScreen(
                        state = uiState,
                        onBack = { navController.popBackStack() },
                        onMarkAllRead = { vm.markAllNotificationsRead() }
                    )
                }

                composable(DanayarRoutes.OFFLINE_STATE) {
                    OfflineStateScreen(
                        state = uiState,
                        onBack = { navController.popBackStack() },
                        onOpenLesson = { lessonId -> navController.navigate(DanayarRoutes.lessonDetail(lessonId)) },
                        onDeleteDownloaded = { lessonId -> vm.removeOfflineLessonById(lessonId) }
                    )
                }

                composable(DanayarRoutes.EMPTY_ERROR_STATE) {
                    EmptyAndErrorStateScreen(
                        sources = curriculumRepo.getAllSources(),
                        syncError = uiState.syncErrorMessage,
                        onClearError = { vm.clearNotices() },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(DanayarRoutes.COVERAGE_DASHBOARD) {
                    CoverageDashboardScreen(
                        stats = curriculumRepo.getCoverageStats(),
                        sources = curriculumRepo.getAllSources(),
                        onBack = { navController.popBackStack() },
                        onSelectSubject = { subjectId ->
                            navController.navigate(DanayarRoutes.subjectOverview(subjectId))
                        }
                    )
                }
            }
        }
    }
}
