package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOut
import com.example.data.GameRepository
import com.example.model.StarterLevels
import com.example.ui.auth.AuthScreen
import com.example.ui.screens.CrearScreen
import com.example.ui.screens.ExplorarScreen
import com.example.ui.screens.JugarScreen
import com.example.ui.theme.GameMakerHubTheme
import com.example.viewmodel.GameHubViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_EXPLORAR = "explorar"
const val ROUTE_CREAR = "crear"
const val ROUTE_JUGAR = "jugar/{levelId}"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GameMakerHubTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = { },
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val uid = user.uid
        val displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Creador"
        key(uid) {
            MainHubNavigation(
                currentUserId = uid,
                currentUserDisplayName = displayName,
                onSignOut = {
                    signOut(
                        credentialManager = credentialManager,
                        scope = scope
                    )
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainHubNavigation(
    currentUserId: String,
    currentUserDisplayName: String,
    onSignOut: () -> Unit
) {
    val viewModel: GameHubViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                GameHubViewModel(
                    repository = GameRepository(db),
                    currentUserId = currentUserId,
                    currentUserDisplayName = currentUserDisplayName
                )
            }
        }
    )

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_EXPLORAR
    val isPlayingRoute = currentRoute.startsWith("jugar")

    val userLevelsState by viewModel.userLevelsState.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfileState.collectAsStateWithLifecycle()
    val editorState by viewModel.editorState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearMessage()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                if (!isPlayingRoute) {
                    CenterAlignedTopAppBar(
                        title = {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        },
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                }
            },
            bottomBar = {
                if (!isPlayingRoute && !useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        NavigationBarItem(
                            selected = currentRoute == ROUTE_EXPLORAR,
                            onClick = {
                                navController.navigate(ROUTE_EXPLORAR) {
                                    popUpTo(ROUTE_EXPLORAR) { inclusive = false }
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == ROUTE_EXPLORAR) Icons.Filled.Explore else Icons.Outlined.Explore,
                                    contentDescription = stringResource(R.string.tab_explore)
                                )
                            },
                            label = { Text(stringResource(R.string.tab_explore)) },
                            modifier = Modifier.testTag("nav_tab_explorar")
                        )
                        NavigationBarItem(
                            selected = currentRoute == ROUTE_CREAR,
                            onClick = {
                                navController.navigate(ROUTE_CREAR) {
                                    popUpTo(ROUTE_EXPLORAR) { inclusive = false }
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == ROUTE_CREAR) Icons.Filled.Build else Icons.Outlined.Build,
                                    contentDescription = stringResource(R.string.tab_create)
                                )
                            },
                            label = { Text(stringResource(R.string.tab_create)) },
                            modifier = Modifier.testTag("nav_tab_crear")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (!isPlayingRoute && useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        NavigationRailItem(
                            selected = currentRoute == ROUTE_EXPLORAR,
                            onClick = {
                                navController.navigate(ROUTE_EXPLORAR) {
                                    popUpTo(ROUTE_EXPLORAR) { inclusive = false }
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == ROUTE_EXPLORAR) Icons.Filled.Explore else Icons.Outlined.Explore,
                                    contentDescription = stringResource(R.string.tab_explore)
                                )
                            },
                            label = { Text(stringResource(R.string.tab_explore)) },
                            modifier = Modifier.testTag("rail_tab_explorar")
                        )
                        NavigationRailItem(
                            selected = currentRoute == ROUTE_CREAR,
                            onClick = {
                                navController.navigate(ROUTE_CREAR) {
                                    popUpTo(ROUTE_EXPLORAR) { inclusive = false }
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == ROUTE_CREAR) Icons.Filled.Build else Icons.Outlined.Build,
                                    contentDescription = stringResource(R.string.tab_create)
                                )
                            },
                            label = { Text(stringResource(R.string.tab_create)) },
                            modifier = Modifier.testTag("rail_tab_crear")
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_EXPLORAR
                    ) {
                        composable(ROUTE_EXPLORAR) {
                            ExplorarScreen(
                                userLevelsState = userLevelsState,
                                userProfile = userProfile,
                                userDisplayName = currentUserDisplayName,
                                onPlayLevel = { level ->
                                    navController.navigate("jugar/${level.id}")
                                },
                                onEditLevel = { level ->
                                    viewModel.loadLevelForEditing(level)
                                    navController.navigate(ROUTE_CREAR) {
                                        popUpTo(ROUTE_EXPLORAR) { inclusive = false }
                                        launchSingleTop = true
                                    }
                                },
                                onDeleteLevel = { levelId ->
                                    viewModel.deleteLevel(levelId)
                                },
                                onNavigateToCreate = {
                                    viewModel.clearEditor()
                                    navController.navigate(ROUTE_CREAR) {
                                        popUpTo(ROUTE_EXPLORAR) { inclusive = false }
                                        launchSingleTop = true
                                    }
                                },
                                onSignOut = onSignOut
                            )
                        }

                        composable(ROUTE_CREAR) {
                            CrearScreen(
                                editorState = editorState,
                                onNameChange = viewModel::updateLevelName,
                                onSelectTool = viewModel::selectTool,
                                onCellInteract = viewModel::applyToolAtCell,
                                onClearEditor = viewModel::clearEditor,
                                onPublish = {
                                    viewModel.publishOrSaveLevel {
                                        navController.navigate(ROUTE_EXPLORAR) {
                                            popUpTo(ROUTE_EXPLORAR) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    }
                                }
                            )
                        }

                        composable(
                            route = ROUTE_JUGAR,
                            arguments = listOf(navArgument("levelId") { type = NavType.StringType })
                        ) { entry ->
                            val levelId = entry.arguments?.getString("levelId") ?: ""
                            val level = viewModel.findLevelById(levelId) ?: StarterLevels.levels.first()
                            JugarScreen(
                                level = level,
                                onExit = { navController.popBackStack() },
                                onLevelWon = { viewModel.recordPlayResult(level.id, won = true) }
                            )
                        }
                    }
                }
            }
        }
    }
}
