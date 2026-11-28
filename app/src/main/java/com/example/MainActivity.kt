package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.HyperBankRepository
import com.example.data.ServerBridgePreferences
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.signOutHyperBank
import com.example.ui.screens.CardsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ParticleLabScreen
import com.example.ui.screens.TransfersScreen
import com.example.ui.theme.CoolSlate
import com.example.ui.theme.DeepSapphire
import com.example.ui.theme.HyperBankTheme
import com.example.ui.theme.HyperCobalt
import com.example.ui.theme.MidnightAbyss
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.QuantumCyan
import com.example.ui.theme.StarlightWhite
import com.example.ui.viewmodel.HyperBankViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class HyperTab(val label: String, val icon: ImageVector, val testTag: String) {
    HOME("Главная", Icons.Rounded.Home, "nav_home"),
    CARDS("Карты", Icons.Rounded.CreditCard, "nav_cards"),
    TRANSFERS("Переводы", Icons.AutoMirrored.Rounded.Send, "nav_transfers"),
    PARTICLES("FX Ядро", Icons.Rounded.Hub, "nav_particles")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            HyperBankTheme {
                HyperBankAppRoot()
            }
        }
    }
}

@Composable
fun HyperBankAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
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
        key(uid) {
            HyperBankMainShell(
                currentUserId = uid,
                onSignOut = {
                    signOutHyperBank(credentialManager, scope) {
                        currentUser = null
                    }
                }
            )
        }
    }
}

@Composable
private fun HyperBankMainShell(
    currentUserId: String,
    onSignOut: () -> Unit
) {
    val viewModel: HyperBankViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                HyperBankViewModel(
                    repository = HyperBankRepository(db),
                    preferences = ServerBridgePreferences(app),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val cardsState by viewModel.cardsState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val fxSettings by viewModel.fxSettings.collectAsStateWithLifecycle()
    val burstTrigger by viewModel.burstTrigger.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val legacyServerUrl by viewModel.legacyServerUrl.collectAsStateWithLifecycle()
    val pingResult by viewModel.serverPingResult.collectAsStateWithLifecycle()
    val isPinging by viewModel.isPingingServer.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(HyperTab.HOME) }
    val snackbarHostState = remember { SnackbarHostState() }

    BackHandler(enabled = currentTab != HyperTab.HOME) {
        currentTab = HyperTab.HOME
    }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(ObsidianVoid, MidnightAbyss, ObsidianVoid))
            )
    ) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = DeepSapphire.copy(alpha = 0.94f),
                        tonalElevation = 0.dp
                    ) {
                        HyperTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ObsidianVoid,
                                    selectedTextColor = QuantumCyan,
                                    indicatorColor = QuantumCyan,
                                    unselectedIconColor = CoolSlate,
                                    unselectedTextColor = CoolSlate
                                ),
                                modifier = Modifier.testTag(tab.testTag)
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
                if (useNavRail) {
                    NavigationRail(
                        containerColor = DeepSapphire.copy(alpha = 0.94f)
                    ) {
                        HyperTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ObsidianVoid,
                                    selectedTextColor = QuantumCyan,
                                    indicatorColor = QuantumCyan,
                                    unselectedIconColor = CoolSlate,
                                    unselectedTextColor = CoolSlate
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    AnimatedContent(
                        targetState = currentTab,
                        transitionSpec = {
                            (fadeIn(animationSpec = tween(220)) + slideInHorizontally(tween(220)) { it / 16 })
                                .togetherWith(fadeOut(tween(160)) + slideOutHorizontally(tween(160)) { -it / 16 })
                        },
                        label = "tabTransition"
                    ) { tab ->
                        when (tab) {
                            HyperTab.HOME -> HomeScreen(
                                profileState = profileState,
                                cardsState = cardsState,
                                transactionsState = transactionsState,
                                fxSettings = fxSettings,
                                burstTrigger = burstTrigger,
                                onCycleFormation = viewModel::selectFormation,
                                onNavigateToTransfers = { currentTab = HyperTab.TRANSFERS },
                                onNavigateToCards = { currentTab = HyperTab.CARDS },
                                onNavigateToParticleLab = { currentTab = HyperTab.PARTICLES },
                                onQuickTopUp = { p, c, amount ->
                                    viewModel.topUpCard(p, c, amount)
                                },
                                onSignOut = onSignOut
                            )

                            HyperTab.CARDS -> CardsScreen(
                                profileState = profileState,
                                cardsState = cardsState,
                                onToggleFreeze = viewModel::toggleCardFreeze,
                                onUpdateLimit = viewModel::updateCardLimit,
                                onCreateCard = viewModel::createCard,
                                onDeleteCard = viewModel::deleteCard
                            )

                            HyperTab.TRANSFERS -> TransfersScreen(
                                profileState = profileState,
                                cardsState = cardsState,
                                isBusy = isBusy,
                                onExecuteTransfer = viewModel::executeTransfer,
                                onTopUp = viewModel::topUpCard
                            )

                            HyperTab.PARTICLES -> ParticleLabScreen(
                                profileState = profileState,
                                fxSettings = fxSettings,
                                burstTrigger = burstTrigger,
                                legacyServerUrl = legacyServerUrl,
                                pingResult = pingResult,
                                isPinging = isPinging,
                                onSelectFormation = viewModel::selectFormation,
                                onUpdateFxSettings = viewModel::updateFxSettings,
                                onTriggerBurst = viewModel::triggerParticleBurst,
                                onSaveAndPingServer = viewModel::saveAndPingLegacyServer
                            )
                        }
                    }
                }
            }
        }
    }
}
