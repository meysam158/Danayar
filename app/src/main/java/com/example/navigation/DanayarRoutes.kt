package com.example.navigation

object DanayarRoutes {
    const val SPLASH = "splash"
    const val WELCOME = "welcome"
    const val REGISTER = "register"
    const val LOGIN = "login"
    const val GUEST_ACCESS = "guest_access"
    const val GRADE_SELECTION = "grade_selection"
    const val TRACK_SELECTION = "track_selection"
    const val SUBJECT_SELECTION = "subject_selection"
    const val DIAGNOSTIC = "diagnostic"
    const val DIAGNOSTIC_HUB = "diagnostic_hub"
    const val DIAGNOSTIC_REPORT = "diagnostic_report"
    const val PERSONALIZED_PLAN = "personalized_plan"

    const val HOME_DASHBOARD = "home_dashboard"
    const val LEARNING_PATH = "learning_path"
    const val GRADE_OVERVIEW = "grade_overview"
    const val SUBJECT_OVERVIEW = "subject_overview/{subjectId}"
    const val CHAPTER_LIST = "chapter_list/{subjectId}"
    const val CHAPTER_DETAIL = "chapter_detail/{chapterId}"
    const val LESSON_DETAIL = "lesson_detail/{lessonId}"
    const val INTERACTIVE_EXERCISE = "interactive_exercise/{lessonId}"
    const val LESSON_RESULTS = "lesson_results/{lessonId}/{score}/{xp}/{mistakes}"

    const val AI_TUTOR = "ai_tutor"
    const val CAMERA_SOLVER = "camera_solver"
    const val AI_EXPLANATION = "ai_explanation"

    const val EXAM_CENTER = "exam_center"
    const val EXAM_INTERFACE = "exam_interface/{examId}"
    const val EXAM_RESULTS = "exam_results"

    const val FLASHCARDS = "flashcards"
    const val PROGRESS_ANALYTICS = "progress_analytics"
    const val LEADERBOARD = "leaderboard"
    const val MISSIONS = "missions"
    const val ACHIEVEMENTS = "achievements"

    const val PARENT_DASHBOARD = "parent_dashboard"
    const val TEACHER_CLASSROOM = "teacher_classroom"

    const val VIP_PLANS = "vip_plans"
    const val FAMILY_PLAN = "family_plan"
    const val PACKAGE_STORE = "package_store"
    const val PAYMENT_RESULT = "payment_result"

    const val PROFILE = "profile"
    const val SETTINGS = "settings"
    const val NOTIFICATIONS = "notifications"
    const val OFFLINE_STATE = "offline_state"
    const val EMPTY_ERROR_STATE = "empty_error_state"
    const val COVERAGE_DASHBOARD = "coverage_dashboard"

    fun subjectOverview(subjectId: String) = "subject_overview/$subjectId"
    fun chapterList(subjectId: String) = "chapter_list/$subjectId"
    fun chapterDetail(chapterId: String) = "chapter_detail/$chapterId"
    fun lessonDetail(lessonId: String) = "lesson_detail/$lessonId"
    fun interactiveExercise(lessonId: String) = "interactive_exercise/$lessonId"
    fun lessonResults(lessonId: String, score: Int, xp: Int, mistakes: Int) =
        "lesson_results/$lessonId/$score/$xp/$mistakes"
    fun examInterface(examId: String) = "exam_interface/$examId"
}
