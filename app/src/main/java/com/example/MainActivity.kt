package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.ai.TreasureGuardianAi
import com.example.data.firebase.TreasureRepository
import com.example.data.firebase.configureAppCheck
import com.example.data.local.AppDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.signOutUser
import com.example.ui.components.GameRuneDivider
import com.example.ui.screens.AiGuardianPage
import com.example.ui.screens.MapSandboxScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QuestsScreen
import com.example.ui.theme.GameAbyssDeep
import com.example.ui.theme.GameAbyssSurface
import com.example.ui.theme.GameBorderSubtle
import com.example.ui.theme.GameGoldRim
import com.example.ui.theme.OnGameText
import com.example.ui.theme.TreasureGoldBright
import com.example.ui.theme.XazinaLabirintiTheme
import com.example.ui.viewmodel.TreasureViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

const val ROUTE_MAP = "map"
const val ROUTE_QUESTS = "quests"
const val ROUTE_AI = "ai"
const val ROUTE_PROFILE = "profile"

private data class GameModeTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

private val GAME_TABS = listOf(
    GameModeTab(ROUTE_MAP, "3D Xarita", Icons.Rounded.AccountTree, "nav_map"),
    GameModeTab(ROUTE_QUESTS, "Kvestlar", Icons.Rounded.Explore, "nav_quests"),
    GameModeTab(ROUTE_AI, "Bosqichlar", Icons.Rounded.MenuBook, "nav_ai"),
    GameModeTab(ROUTE_PROFILE, "Xazina", Icons.Rounded.EmojiEvents, "nav_profile")
)

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        // STEP 2: Enable Edge-to-Edge & render 3D Treasure Labyrinth Game UI
        enableEdgeToEdge()
        setContent {
            XazinaLabirintiTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = GameAbyssDeep
                ) {
                    AppNavigation()
                }
            }
        }
    }
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val uid = currentUser?.uid
    val displayName = currentUser?.displayName ?: "Mehmon"

    key(uid ?: "guest") {
        TreasureGameShell(
            currentUserId = uid,
            displayName = displayName
        )
    }
}

@Composable
fun TreasureGameShell(
    currentUserId: String?,
    displayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: TreasureViewModel = viewModel(
        key = currentUserId ?: "guest",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val repository = TreasureRepository(db)
                val aiGuardian = TreasureGuardianAi()
                val questDao = AppDatabase.getInstance(app).questDao()
                val prefsRepo = UserPreferencesRepository(app)
                TreasureViewModel(
                    repository = repository,
                    aiGuardian = aiGuardian,
                    questDao = questDao,
                    prefsRepo = prefsRepo,
                    currentUserId = currentUserId,
                    displayName = displayName
                )
            }
        }
    )

    val sandboxState by viewModel.sandboxState.collectAsStateWithLifecycle()
    val activeQuest by viewModel.activeQuest.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val isGeneratingAiQuest by viewModel.isGeneratingQuest.collectAsStateWithLifecycle()
    val questGenError by viewModel.questGenError.collectAsStateWithLifecycle()
    val userSettings by viewModel.userSettings.collectAsStateWithLifecycle()
    val questsCatalog by viewModel.questsCatalog.collectAsStateWithLifecycle()
    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val savedTreesState by viewModel.savedTreesState.collectAsStateWithLifecycle()
    val questProgressState by viewModel.questProgressState.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_MAP

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = GameAbyssDeep,
        topBar = {
            GameTopHudHeader(
                currentRoute = currentRoute,
                isAuthenticated = currentUserId != null,
                displayName = displayName,
                onSelectTab = ::navigateTo
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(GameAbyssDeep)
        ) {
            NavHost(
                navController = navController,
                startDestination = ROUTE_MAP,
                modifier = Modifier.fillMaxSize()
            ) {
                composable(ROUTE_MAP) {
                    MapSandboxScreen(
                        state = sandboxState,
                        hapticsEnabled = userSettings.hapticsEnabled,
                        isAuthenticated = currentUserId != null,
                        onInputChanged = viewModel::onInputChanged,
                        onInsertClick = viewModel::insertFromInput,
                        onSearchClick = viewModel::searchFromInput,
                        onTraversalClick = viewModel::startTraversal,
                        onTogglePlayPause = viewModel::togglePlayPause,
                        onStepForward = viewModel::stepForward,
                        onStepBackward = viewModel::stepBackward,
                        onIslandTapped = viewModel::onSandboxIslandTapped,
                        onDismissInspector = viewModel::dismissNodeInspector,
                        onLoadPreset = viewModel::loadPreset,
                        onRandomTree = viewModel::generateRandomTree,
                        onAddManyNodes = { viewModel.addRandomNodes(5) },
                        onClearTree = viewModel::clearTree,
                        onSaveTree = viewModel::saveCurrentTree,
                        onClearSaveFeedback = viewModel::clearSaveFeedback,
                        onOpenAiPage = { navigateTo(ROUTE_AI) },
                        onNavigateProfile = { navigateTo(ROUTE_PROFILE) }
                    )
                }
                composable(ROUTE_QUESTS) {
                    QuestsScreen(
                        quests = questsCatalog,
                        questProgressState = questProgressState,
                        activeQuest = activeQuest,
                        isGeneratingAiQuest = isGeneratingAiQuest,
                        questGenError = questGenError,
                        hapticsEnabled = userSettings.hapticsEnabled,
                        onStartQuest = viewModel::startQuest,
                        onExitQuest = viewModel::exitQuest,
                        onToggleHint = viewModel::toggleQuestHint,
                        onQuestIslandTapped = viewModel::onQuestIslandTapped,
                        onQuestGhostSlotTapped = viewModel::onQuestGhostSlotTapped,
                        onGenerateAiQuest = { viewModel.generateAndLaunchAiQuest() },
                        onClearQuestGenError = viewModel::clearQuestGenError
                    )
                }
                composable(ROUTE_AI) {
                    AiGuardianPage(
                        currentRoot = sandboxState.root,
                        aiState = aiState,
                        onAskQuestion = viewModel::askAiGuardian,
                        onRunLessonStage = { stage ->
                            viewModel.runLessonStage(stage)
                            navigateTo(ROUTE_MAP)
                        }
                    )
                }
                composable(ROUTE_PROFILE) {
                    ProfileScreen(
                        isAuthenticated = currentUserId != null,
                        displayName = displayName,
                        userProfileState = userProfileState,
                        savedTreesState = savedTreesState,
                        userSettings = userSettings,
                        onAnimationSpeedChange = viewModel::setAnimationSpeed,
                        onHapticsToggle = viewModel::setHapticsEnabled,
                        onLoadSavedTree = { tree ->
                            viewModel.loadSavedTree(tree.values.map { it.toInt() }, tree.title)
                            navigateTo(ROUTE_MAP)
                        },
                        onDeleteSavedTree = viewModel::deleteSavedTree,
                        onSignOutClick = {
                            signOutUser(credentialManager, scope)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun GameTopHudHeader(
    currentRoute: String,
    isAuthenticated: Boolean,
    displayName: String,
    onSelectTab: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF040F17), GameAbyssSurface)
                )
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Surface(
                    color = GameGoldRim,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, TreasureGoldBright),
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Map,
                        contentDescription = null,
                        tint = Color(0xFF1F1202),
                        modifier = Modifier.padding(7.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = TreasureGoldBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = if (isAuthenticated) MaterialTheme.colorScheme.primaryContainer else GameAbyssDeep,
                border = BorderStroke(1.dp, if (isAuthenticated) MaterialTheme.colorScheme.primary else GameGoldRim),
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable { onSelectTab(ROUTE_PROFILE) }
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isAuthenticated) displayName.take(16) else "Kirish",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isAuthenticated) Color.White else TreasureGoldBright
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp)
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GAME_TABS.forEach { tab ->
                val selected = currentRoute == tab.route
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) GameGoldRim else GameAbyssDeep.copy(alpha = 0.85f),
                    border = BorderStroke(
                        width = 1.2.dp,
                        color = if (selected) TreasureGoldBright else GameBorderSubtle
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectTab(tab.route) }
                        .testTag(tab.testTag)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = null,
                            tint = if (selected) Color(0xFF1F1202) else TreasureGoldBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color(0xFF1F1202) else OnGameText
                        )
                    }
                }
            }
        }

        GameRuneDivider()
    }
}
