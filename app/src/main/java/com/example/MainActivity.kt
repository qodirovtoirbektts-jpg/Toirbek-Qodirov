package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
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
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.components.AiGuardianSheet
import com.example.ui.screens.MapSandboxScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QuestsScreen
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
const val ROUTE_PROFILE = "profile"

private data class NavItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NAV_ITEMS = listOf(
    NavItem(ROUTE_MAP, R.string.nav_map, Icons.Rounded.Map, Icons.Outlined.Map, "nav_map"),
    NavItem(ROUTE_QUESTS, R.string.nav_quests, Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_quests"),
    NavItem(ROUTE_PROFILE, R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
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

        // STEP 2: Enable Edge-to-Edge & render Compose UI
        enableEdgeToEdge()
        setContent {
            XazinaLabirintiTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppNavigation()
                }
            }
        }
    }
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = { })
    } else {
        key(user.uid) {
            AuthenticatedLabirintApp(
                currentUserId = user.uid,
                displayName = user.displayName ?: "Sarguzashtchi"
            )
        }
    }
}

@Composable
fun AuthenticatedLabirintApp(
    currentUserId: String,
    displayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: TreasureViewModel = viewModel(
        key = currentUserId,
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
    var showAiSheet by remember { mutableStateOf(false) }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        NAV_ITEMS.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag)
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
                    NavigationRail {
                        NAV_ITEMS.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_MAP,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_MAP) {
                        MapSandboxScreen(
                            state = sandboxState,
                            hapticsEnabled = userSettings.hapticsEnabled,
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
                            onClearTree = viewModel::clearTree,
                            onSaveTree = viewModel::saveCurrentTree,
                            onClearSaveFeedback = viewModel::clearSaveFeedback,
                            onOpenAiGuardian = { showAiSheet = true }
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
                    composable(ROUTE_PROFILE) {
                        ProfileScreen(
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

    if (showAiSheet) {
        AiGuardianSheet(
            aiState = aiState,
            onAskQuestion = viewModel::askAiGuardian,
            onDismiss = { showAiSheet = false }
        )
    }
}
