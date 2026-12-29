package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.SacredScalesRepository
import com.example.data.authStateFlow
import com.example.data.signOutUser
import com.example.game.AppTab
import com.example.game.GameViewModel
import com.example.game.ScreenMode
import com.example.game.UiState
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BattleScreen
import com.example.ui.screens.ChronicleScreen
import com.example.ui.screens.EndingScreen
import com.example.ui.screens.JourneyHomeScreen
import com.example.ui.screens.PantheonSelectScreen
import com.example.ui.screens.SanctumScreen
import com.example.ui.screens.StoryScreen
import com.example.ui.theme.SacredScalesTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SacredScalesTheme {
                SacredScalesAppRoot()
            }
        }
    }
}

@Composable
private fun SacredScalesAppRoot() {
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = { /* AuthStateListener handles transition automatically */ })
    } else {
        key(user.uid) {
            AuthenticatedGameShell(
                currentUserId = user.uid,
                displayName = user.displayName.orEmpty(),
                email = user.email.orEmpty(),
            )
        }
    }
}

@Composable
private fun AuthenticatedGameShell(
    currentUserId: String,
    displayName: String,
    email: String,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: GameViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                GameViewModel(
                    repository = SacredScalesRepository(db),
                    currentUserId = currentUserId,
                )
            }
        },
    )

    val session by viewModel.session.collectAsStateWithLifecycle()
    val runsState by viewModel.runsState.collectAsStateWithLifecycle()
    val chronicleState by viewModel.chronicleState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(session.errorMessage) {
        val msg = session.errorMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissError()
        }
    }

    LaunchedEffect(runsState) {
        val loaded = (runsState as? UiState.Success)?.data
        if (loaded != null) {
            viewModel.maybeAutoOpenPantheonForNewPlayer(loaded)
        }
    }

    val showBottomBar = session.screenMode == ScreenMode.TAB_ROOT

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    windowInsets = WindowInsets.navigationBars,
                ) {
                    val colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    NavigationBarItem(
                        selected = session.selectedTab == AppTab.JOURNEY,
                        onClick = { viewModel.selectTab(AppTab.JOURNEY) },
                        icon = {
                            Icon(
                                imageVector = if (session.selectedTab == AppTab.JOURNEY) Icons.Rounded.Explore
                                else Icons.Outlined.Explore,
                                contentDescription = "Journey",
                            )
                        },
                        label = { Text("Journey") },
                        colors = colors,
                        modifier = Modifier.testTag("nav_journey"),
                    )
                    NavigationBarItem(
                        selected = session.selectedTab == AppTab.CHRONICLE,
                        onClick = { viewModel.selectTab(AppTab.CHRONICLE) },
                        icon = {
                            Icon(
                                imageVector = if (session.selectedTab == AppTab.CHRONICLE) Icons.Rounded.HistoryEdu
                                else Icons.Outlined.HistoryEdu,
                                contentDescription = "Chronicle",
                            )
                        },
                        label = { Text("Chronicle") },
                        colors = colors,
                        modifier = Modifier.testTag("nav_chronicle"),
                    )
                    NavigationBarItem(
                        selected = session.selectedTab == AppTab.SANCTUM,
                        onClick = { viewModel.selectTab(AppTab.SANCTUM) },
                        icon = {
                            Icon(
                                imageVector = if (session.selectedTab == AppTab.SANCTUM) Icons.Rounded.Person
                                else Icons.Outlined.Person,
                                contentDescription = "Sanctum",
                            )
                        },
                        label = { Text("Sanctum") },
                        colors = colors,
                        modifier = Modifier.testTag("nav_sanctum"),
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (session.screenMode) {
                ScreenMode.TAB_ROOT -> when (session.selectedTab) {
                    AppTab.JOURNEY -> JourneyHomeScreen(
                        runsState = runsState,
                        onBeginNewJourney = viewModel::openPantheonSelect,
                        onContinueRun = viewModel::resumeRun,
                        onSelectFeaturedPantheon = { pantheonId ->
                            viewModel.previewPantheon(pantheonId)
                            viewModel.openPantheonSelect()
                        },
                    )

                    AppTab.CHRONICLE -> ChronicleScreen(
                        runsState = runsState,
                        chronicleState = chronicleState,
                    )

                    AppTab.SANCTUM -> SanctumScreen(
                        displayName = displayName,
                        email = email,
                        runsState = runsState,
                        onResumeRun = viewModel::resumeRun,
                        onDeleteRun = viewModel::deleteRun,
                        onSignOut = {
                            signOutUser(credentialManager = credentialManager, scope = scope)
                        },
                    )
                }

                ScreenMode.PANTHEON_SELECT -> PantheonSelectScreen(
                    selectedPantheonId = session.selectedPantheonId,
                    selectedAlignmentId = session.selectedAlignmentId,
                    isSaving = session.isSaving,
                    onSelectPantheon = viewModel::previewPantheon,
                    onSelectAlignment = viewModel::selectAlignment,
                    onConfirmStart = viewModel::startNewJourney,
                    onBack = viewModel::navigateBackToRoot,
                )

                ScreenMode.STORY -> {
                    val run = session.currentRun
                    if (run != null) {
                        StoryScreen(
                            run = run,
                            displayedNodeId = session.pendingStoryNodeId ?: run.nodeId,
                            pendingOutcomeText = session.pendingBannerMessage,
                            pendingEnemyId = session.pendingStoryAdvanceEnemyId,
                            onChoiceSelected = viewModel::makeStoryChoice,
                            onProceedFromOutcome = viewModel::proceedFromStoryOutcome,
                            onBack = viewModel::navigateBackToRoot,
                        )
                    } else {
                        LaunchedEffect(Unit) { viewModel.navigateBackToRoot() }
                    }
                }

                ScreenMode.BATTLE -> {
                    val run = session.currentRun
                    if (run != null) {
                        BattleScreen(
                            run = run,
                            battleLog = session.battleLog,
                            showDilemmaModal = session.showDilemmaModal,
                            victoryEnemyId = session.battleVictoryEnemyId,
                            defeatEnemyId = session.battleDefeatEnemyId,
                            onAction = viewModel::performBattleAction,
                            onResolveDilemma = viewModel::resolveBattleDilemma,
                            onContinueAfterVictory = viewModel::advanceAfterBattleVictory,
                            onOpenDefeatEnding = viewModel::openDefeatEnding,
                            onBack = viewModel::navigateBackToRoot,
                        )
                    } else {
                        LaunchedEffect(Unit) { viewModel.navigateBackToRoot() }
                    }
                }

                ScreenMode.ENDING -> {
                    val run = session.currentRun
                    if (run != null) {
                        EndingScreen(
                            run = run,
                            onNewJourney = viewModel::openPantheonSelect,
                            onOpenChronicle = { viewModel.selectTab(AppTab.CHRONICLE) },
                            onBackHome = viewModel::navigateBackToRoot,
                        )
                    } else {
                        LaunchedEffect(Unit) { viewModel.navigateBackToRoot() }
                    }
                }
            }
        }
    }
}
