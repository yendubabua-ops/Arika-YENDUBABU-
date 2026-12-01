package com.example

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOutUser
import com.example.data.CurriculumRepository
import com.example.data.UserProgressRepository
import com.example.model.ExamPaper
import com.example.model.TextbookLesson
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ExamResultScreen
import com.example.ui.screens.ExamScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LessonDetailScreen
import com.example.ui.screens.PapersHubScreen
import com.example.ui.screens.SavedAndProfileScreen
import com.example.ui.screens.StudyPaperScreen
import com.example.ui.screens.TextbooksScreen
import com.example.ui.theme.ApSaSocialTheme
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

enum class MainTab(val labelTe: String) {
    HOME("హోమ్"),
    TEXTBOOKS("పాఠ్యాంశాలు"),
    PAPERS("పేపర్లు"),
    SAVED("చరిత్ర")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val credentialManager = CredentialManager.create(this)
        if (isDeviceOnline(this)) {
            attemptAutoSignIn(
                context = this,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = lifecycleScope
            )
        }

        setContent {
            ApSaSocialTheme {
                AppContent()
            }
        }
    }
}

private fun isDeviceOnline(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        ?: return false
    val network = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(network) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var continueOffline by remember { mutableStateOf(true) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                continueOffline = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    when {
        user != null -> {
            key(user.uid) {
                AppShell(
                    user = user,
                    onRequestSignIn = {}
                )
            }
        }

        continueOffline -> {
            key("offline_study_mode") {
                AppShell(
                    user = null,
                    onRequestSignIn = { continueOffline = false }
                )
            }
        }

        else -> {
            AuthScreen(
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    continueOffline = false
                },
                onContinueOffline = {
                    continueOffline = true
                }
            )
        }
    }
}

@Composable
private fun AppShell(
    user: FirebaseUser?,
    onRequestSignIn: () -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val vmKey = user?.uid ?: "offline_study_mode"

    val viewModel: MainViewModel = viewModel(
        key = vmKey,
        factory = remember(vmKey, appContext) {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val progressRepo = if (user != null) {
                        UserProgressRepository(appContext)
                    } else {
                        null
                    }
                    return MainViewModel(
                        curriculumRepo = CurriculumRepository(appContext),
                        progressRepo = progressRepo,
                        currentUserId = user?.uid
                    ) as T
                }
            }
        }
    )

    val classLevels by viewModel.classLevels.collectAsStateWithLifecycle()
    val examPapers by viewModel.examPapers.collectAsStateWithLifecycle()
    val isLoadingContent by viewModel.isLoadingContent.collectAsStateWithLifecycle()
    val activeExam by viewModel.activeExam.collectAsStateWithLifecycle()
    val examResult by viewModel.examResult.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val attemptsState by viewModel.examAttemptsState.collectAsStateWithLifecycle()
    val bookmarksState by viewModel.bookmarksState.collectAsStateWithLifecycle()
    val lessonProgressState by viewModel.lessonProgressState.collectAsStateWithLifecycle()

    val attemptsList = (attemptsState as? UiState.Success)?.data.orEmpty()
    val bookmarksList = (bookmarksState as? UiState.Success)?.data.orEmpty()
    val progressList = (lessonProgressState as? UiState.Success)?.data.orEmpty()
    val bookmarkedIds = remember(bookmarksList) { bookmarksList.map { it.questionId }.toSet() }

    var activeTab by remember { mutableStateOf(MainTab.HOME) }
    var selectedClassId by remember { mutableStateOf<String?>(null) }
    var selectedPaperCategory by remember { mutableStateOf("MODEL") }
    var openedLessonPair by remember { mutableStateOf<Pair<TextbookLesson, Int>?>(null) }
    var openedStudyPaper by remember { mutableStateOf<ExamPaper?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeStatusMessage()
        }
    }

    val currentExam = activeExam
    val currentResult = examResult
    val currentLessonPair = openedLessonPair
    val currentStudyPaper = openedStudyPaper

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { outerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(outerPadding)
        ) {
            when {
                currentExam != null -> {
                    ExamScreen(
                        examState = currentExam,
                        bookmarkedIds = bookmarkedIds,
                        onSelectOption = viewModel::selectAnswer,
                        onClearOption = viewModel::clearAnswer,
                        onToggleMarkForReview = viewModel::toggleMarkForReview,
                        onGoToQuestion = viewModel::goToQuestion,
                        onToggleBookmark = { question, isCurrently ->
                            viewModel.toggleBookmark(
                                question = question,
                                lessonTitle = currentExam.config.titleTe,
                                currentlyBookmarked = isCurrently
                            )
                        },
                        onSubmitExam = viewModel::submitActiveExam,
                        onExitExam = viewModel::abandonActiveExam
                    )
                }

                currentResult != null -> {
                    ExamResultScreen(
                        result = currentResult,
                        bookmarkedIds = bookmarkedIds,
                        onBack = viewModel::clearExamResult,
                        onRetake = viewModel::retakeLastExam,
                        onToggleBookmark = { question, isCurrently ->
                            viewModel.toggleBookmark(
                                question = question,
                                lessonTitle = currentResult.titleTe,
                                currentlyBookmarked = isCurrently
                            )
                        }
                    )
                }

                currentLessonPair != null -> {
                    val (lesson, initialTab) = currentLessonPair
                    val progress = progressList.firstOrNull { it.lessonId == lesson.id }
                    LessonDetailScreen(
                        lesson = lesson,
                        initialTab = initialTab,
                        progress = progress,
                        bookmarkedIds = bookmarkedIds,
                        onBack = { openedLessonPair = null },
                        onToggleTextbookCompleted = { completed ->
                            viewModel.markTextbookCompleted(lesson, completed)
                        },
                        onMarkBitsReviewed = { reviewed ->
                            viewModel.markBitsReviewed(lesson, reviewed)
                        },
                        onToggleBookmark = { question, isCurrently ->
                            viewModel.toggleBookmark(
                                question = question,
                                lessonTitle = "${lesson.classNameTe} - ${lesson.titleTe}",
                                currentlyBookmarked = isCurrently
                            )
                        },
                        onStartPracticeExam = { limit ->
                            viewModel.startLessonPractice(lesson, limit)
                        }
                    )
                }

                currentStudyPaper != null -> {
                    StudyPaperScreen(
                        paper = currentStudyPaper,
                        bookmarkedIds = bookmarkedIds,
                        onBack = { openedStudyPaper = null },
                        onStartOnlineExam = {
                            val paper = currentStudyPaper
                            openedStudyPaper = null
                            viewModel.startPaperOnlineExam(paper)
                        },
                        onToggleBookmark = { question, isCurrently ->
                            viewModel.toggleBookmark(
                                question = question,
                                lessonTitle = currentStudyPaper.titleTe,
                                currentlyBookmarked = isCurrently
                            )
                        }
                    )
                }

                else -> {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useRail = maxWidth >= 680.dp

                        Scaffold(
                            contentWindowInsets = WindowInsets.statusBars,
                            bottomBar = {
                                if (!useRail) {
                                    NavigationBar(
                                        windowInsets = WindowInsets.navigationBars
                                    ) {
                                        MainTab.entries.forEach { tab ->
                                            val selected = activeTab == tab
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { activeTab = tab },
                                                icon = {
                                                    Icon(
                                                        imageVector = tabIcon(tab, selected),
                                                        contentDescription = tab.labelTe
                                                    )
                                                },
                                                label = { Text(tab.labelTe) },
                                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                            )
                                        }
                                    }
                                }
                            }
                        ) { innerPadding ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                if (useRail) {
                                    NavigationRail(
                                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                                    ) {
                                        MainTab.entries.forEach { tab ->
                                            val selected = activeTab == tab
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = { activeTab = tab },
                                                icon = {
                                                    Icon(
                                                        imageVector = tabIcon(tab, selected),
                                                        contentDescription = tab.labelTe
                                                    )
                                                },
                                                label = { Text(tab.labelTe) },
                                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                                            )
                                        }
                                    }
                                }

                                if (isLoadingContent && classLevels.isEmpty()) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator()
                                    }
                                } else {
                                    when (activeTab) {
                                        MainTab.HOME -> HomeScreen(
                                            userName = user?.displayName?.takeIf { it.isNotBlank() }
                                                ?: user?.phoneNumber?.takeIf { it.isNotBlank() }
                                                ?: "అభ్యర్థి",
                                            isOfflineGuest = user == null,
                                            classLevels = classLevels,
                                            lessonProgress = progressList,
                                            recentAttempts = attemptsList,
                                            bookmarksCount = bookmarksList.size,
                                            onOpenTextbooks = { classId, _ ->
                                                if (classId != null) selectedClassId = classId
                                                activeTab = MainTab.TEXTBOOKS
                                            },
                                            onOpenPapers = { cat ->
                                                selectedPaperCategory = cat
                                                activeTab = MainTab.PAPERS
                                            },
                                            onOpenAttemptReview = viewModel::openSavedAttemptReview,
                                            onOpenSaved = { activeTab = MainTab.SAVED },
                                            onRequestSignIn = onRequestSignIn
                                        )

                                        MainTab.TEXTBOOKS -> TextbooksScreen(
                                            classLevels = classLevels,
                                            lessonProgress = progressList,
                                            selectedClassId = selectedClassId,
                                            onSelectClassId = { selectedClassId = it },
                                            onOpenLesson = { lesson, startBits ->
                                                openedLessonPair = lesson to (if (startBits) 1 else 0)
                                            },
                                            onStartLessonPractice = { lesson ->
                                                viewModel.startLessonPractice(lesson, null)
                                            }
                                        )

                                        MainTab.PAPERS -> PapersHubScreen(
                                            papers = examPapers,
                                            examAttempts = attemptsList,
                                            selectedCategory = selectedPaperCategory,
                                            onSelectCategory = { selectedPaperCategory = it },
                                            onStartOnlineExam = viewModel::startPaperOnlineExam,
                                            onStudyAnswers = { paper -> openedStudyPaper = paper }
                                        )

                                        MainTab.SAVED -> SavedAndProfileScreen(
                                            userName = user?.displayName?.takeIf { it.isNotBlank() }
                                                ?: user?.phoneNumber?.takeIf { it.isNotBlank() }
                                                ?: "ఆఫ్‌లైన్ అభ్యర్థి",
                                            userEmail = user?.email?.takeIf { it.isNotBlank() }
                                                ?: user?.phoneNumber?.takeIf { it.isNotBlank() }
                                                ?: "డేటా లేకుండా ఆఫ్‌లైన్ స్టడీ మోడ్",
                                            isOfflineGuest = user == null,
                                            attemptsState = attemptsState,
                                            bookmarksState = bookmarksState,
                                            onOpenAttemptReview = viewModel::openSavedAttemptReview,
                                            onDeleteBookmark = viewModel::deleteBookmark,
                                            onSignIn = onRequestSignIn,
                                            onSignOut = {
                                                signOutUser(
                                                    credentialManager = credentialManager,
                                                    scope = scope
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun tabIcon(tab: MainTab, selected: Boolean) = when (tab) {
    MainTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
    MainTab.TEXTBOOKS -> if (selected) Icons.AutoMirrored.Filled.MenuBook else Icons.AutoMirrored.Outlined.MenuBook
    MainTab.PAPERS -> if (selected) Icons.AutoMirrored.Filled.Assignment else Icons.AutoMirrored.Outlined.Assignment
    MainTab.SAVED -> if (selected) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder
}
