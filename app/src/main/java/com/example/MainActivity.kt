package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.AppDestination
import com.example.data.model.RankingCategory
import com.example.data.model.SessionRole
import com.example.notifications.SabadouNotificationHelper
import com.example.ui.SabadouUiState
import com.example.ui.SabadouViewModel
import com.example.ui.components.ClubCrestLogo
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DrawAndMatchScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.JogadoresScreen
import com.example.ui.screens.MatchSummaryScreen
import com.example.ui.screens.MensalidadesScreen
import com.example.ui.screens.RankingsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.LocalSabadouColors
import com.example.ui.theme.SabadouPureWhite
import com.example.ui.theme.SabadouTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: SabadouViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            SabadouTheme(themeMode = uiState.session.themeMode) {
                SabadouAppRoot(uiState = uiState, viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SabadouAppRoot(
    uiState: SabadouUiState,
    viewModel: SabadouViewModel
) {
    val colors = LocalSabadouColors.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    if (!uiState.isReady) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.screenBg),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ClubCrestLogo(customCrestPath = null, size = 104.dp)
                CircularProgressIndicator(color = colors.accentRed)
            }
        }
        return
    }

    if (uiState.session.role == SessionRole.NONE) {
        AuthScreen(
            uiState = uiState,
            onDirectorLogin = viewModel::attemptDirectorLogin,
            onGoogleAuthenticated = viewModel::onGoogleAuthenticated,
            onAuthError = viewModel::setAuthError,
            onClaimPlayerSlot = viewModel::claimPlayerSlot,
            onCancelClaim = viewModel::cancelPlayerClaimFlow,
            onClearError = viewModel::clearAuthError
        )
        return
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showLogoutConfirm by remember { mutableStateOf(false) }

    val context = androidx.compose.ui.platform.LocalContext.current
    var askedNotificationPermission by remember { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(uiState.session.role, uiState.session.notifications.channelPush) {
        if (!askedNotificationPermission &&
            uiState.session.notifications.channelPush &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !SabadouNotificationHelper.hasNotificationPermission(context)
        ) {
            askedNotificationPermission = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Handle Android Back button cleanly: close drawer if open, or return to Home from sub-screens
    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }
    BackHandler(enabled = !drawerState.isOpen && uiState.currentDestination != AppDestination.HOME) {
        viewModel.navigateTo(AppDestination.HOME)
    }

    val isDirector = uiState.session.role == SessionRole.DIRECTOR
    val menuItems = remember(isDirector) {
        buildList {
            add(AppDestination.HOME)
            if (isDirector) add(AppDestination.PLAYERS)
            add(AppDestination.GOALS)
            add(AppDestination.ASSISTS)
            add(AppDestination.WINS)
            add(AppDestination.LOSSES)
            add(AppDestination.DRAWS)
            add(AppDestination.DRAW_MATCH)
            add(AppDestination.MATCH_SUMMARY)
            add(AppDestination.DUES)
            add(AppDestination.SETTINGS)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = colors.headerBg,
                drawerContentColor = SabadouPureWhite,
                modifier = Modifier.width(296.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 16.dp)
                ) {
                    // Drawer Club Crest Header
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ClubCrestLogo(
                                customCrestPath = uiState.clubConfig.customCrestUrl,
                                size = 56.dp
                            )
                            Spacer(Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = "SABADOU FC",
                                    fontFamily = BarlowCondensedFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 24.sp,
                                    color = SabadouPureWhite
                                )
                                Text(
                                    text = "Sabadou Football Club",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SabadouPureWhite.copy(alpha = 0.72f)
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Surface(
                            color = if (isDirector) colors.accentRed else SabadouPureWhite.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (isDirector) {
                                    "DIRETORIA • ADMINISTRADOR"
                                } else {
                                    "ATLETA • ${uiState.loggedInPlayer?.name ?: "Jogador"}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = SabadouPureWhite,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = SabadouPureWhite.copy(alpha = 0.15f))
                    Spacer(Modifier.height(8.dp))

                    menuItems.forEach { dest ->
                        val selected = uiState.currentDestination == dest
                        NavigationDrawerItem(
                            label = {
                                Text(
                                    text = dest.label,
                                    style = MaterialTheme.typography.titleSmall
                                )
                            },
                            icon = {
                                Icon(
                                    imageVector = iconForDestination(dest),
                                    contentDescription = null
                                )
                            },
                            selected = selected,
                            badge = when {
                                dest == AppDestination.PLAYERS && uiState.availableSlots.isNotEmpty() -> {
                                    {
                                        Surface(
                                            color = colors.drawAmber,
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text(
                                                text = "${uiState.availableSlots.size}",
                                                color = SabadouPureWhite,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                dest == AppDestination.DUES && isDirector && uiState.pendingDuesPlayers.isNotEmpty() -> {
                                    {
                                        Surface(
                                            color = if (selected) SabadouPureWhite else colors.accentRed,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.testTag("drawer_dues_pending_badge")
                                        ) {
                                            Text(
                                                text = "${uiState.pendingDuesPlayers.size}",
                                                color = if (selected) colors.accentRed else SabadouPureWhite,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                dest == AppDestination.DUES && !isDirector && uiState.isLoggedInPlayerDuesPending -> {
                                    {
                                        Surface(
                                            color = if (selected) SabadouPureWhite else colors.accentRed,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.testTag("drawer_dues_pending_badge")
                                        ) {
                                            Text(
                                                text = "Pendente",
                                                color = if (selected) colors.accentRed else SabadouPureWhite,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                else -> null
                            },
                            onClick = {
                                scope.launch { drawerState.close() }
                                viewModel.navigateTo(dest)
                            },
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 2.dp)
                                .testTag("drawer_item_${dest.route}"),
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = colors.accentRed,
                                selectedIconColor = SabadouPureWhite,
                                selectedTextColor = SabadouPureWhite,
                                unselectedContainerColor = Color.Transparent,
                                unselectedIconColor = SabadouPureWhite.copy(alpha = 0.8f),
                                unselectedTextColor = SabadouPureWhite.copy(alpha = 0.9f)
                            )
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = SabadouPureWhite.copy(alpha = 0.15f))
                    Spacer(Modifier.height(8.dp))

                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = "Sair",
                                style = MaterialTheme.typography.titleSmall
                            )
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null
                            )
                        },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            showLogoutConfirm = true
                        },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .testTag("drawer_item_logout"),
                        colors = NavigationDrawerItemDefaults.colors(
                            unselectedContainerColor = Color.Transparent,
                            unselectedIconColor = colors.accentRed,
                            unselectedTextColor = SabadouPureWhite
                        )
                    )
                }
            }
        }
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = colors.screenBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = colors.headerBg,
                        titleContentColor = SabadouPureWhite,
                        navigationIconContentColor = SabadouPureWhite,
                        actionIconContentColor = SabadouPureWhite
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = { scope.launch { drawerState.open() } },
                            modifier = Modifier.testTag("open_drawer_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Menu,
                                contentDescription = stringResource(R.string.cd_open_drawer)
                            )
                        }
                    },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ClubCrestLogo(
                                customCrestPath = uiState.clubConfig.customCrestUrl,
                                size = 30.dp
                            )
                            Text(
                                text = if (uiState.currentDestination == AppDestination.HOME) {
                                    "SABADOU FC"
                                } else {
                                    uiState.currentDestination.label.uppercase()
                                },
                                fontFamily = BarlowCondensedFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                letterSpacing = 0.8.sp,
                                color = SabadouPureWhite
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = viewModel::refreshNow,
                            enabled = !uiState.isSyncing,
                            modifier = Modifier.testTag("sync_now_button")
                        ) {
                            if (uiState.isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = SabadouPureWhite,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Sincronizar com Supabase"
                                )
                            }
                        }
                    }
                )
            }
        ) { innerPadding ->
            val contentModifier = Modifier.padding(innerPadding)
            when (uiState.currentDestination) {
                    AppDestination.HOME -> HomeScreen(
                        uiState = uiState,
                        onNavigate = viewModel::navigateTo,
                        onSaveHighlights = viewModel::updateWeeklyHighlights,
                        onOpenPollFromPopup = viewModel::openPollFromPopup,
                        onDismissPollPopup = viewModel::dismissPollPopup,
                        onOpenTeamsFromPopup = viewModel::openTeamsFromPopup,
                        onDismissTeamsPopup = viewModel::dismissTeamsPopup,
                        onOpenDuesFromPopup = viewModel::openDuesFromPopup,
                        onDismissDuesPopup = viewModel::dismissDuesPopup,
                        onShowMessage = viewModel::showSnackbar,
                        modifier = contentModifier
                    )

                AppDestination.PLAYERS -> JogadoresScreen(
                    uiState = uiState,
                    onAddPlayer = viewModel::addPlayer,
                    onUpdatePlayer = viewModel::updatePlayerInfo,
                    onUpdatePlayerPhoto = viewModel::updatePlayerPhoto,
                    onUnlinkPlayer = viewModel::unlinkPlayer,
                    modifier = contentModifier
                )

                AppDestination.GOALS -> RankingsScreen(
                    category = RankingCategory.GOALS,
                    uiState = uiState,
                    onAdjustStat = viewModel::adjustPlayerStat,
                    modifier = contentModifier
                )

                AppDestination.ASSISTS -> RankingsScreen(
                    category = RankingCategory.ASSISTS,
                    uiState = uiState,
                    onAdjustStat = viewModel::adjustPlayerStat,
                    modifier = contentModifier
                )

                AppDestination.WINS -> RankingsScreen(
                    category = RankingCategory.WINS,
                    uiState = uiState,
                    onAdjustStat = viewModel::adjustPlayerStat,
                    modifier = contentModifier
                )

                AppDestination.LOSSES -> RankingsScreen(
                    category = RankingCategory.LOSSES,
                    uiState = uiState,
                    onAdjustStat = viewModel::adjustPlayerStat,
                    modifier = contentModifier
                )

                AppDestination.DRAWS -> RankingsScreen(
                    category = RankingCategory.DRAWS,
                    uiState = uiState,
                    onAdjustStat = viewModel::adjustPlayerStat,
                    modifier = contentModifier
                )

                AppDestination.DRAW_MATCH -> DrawAndMatchScreen(
                    uiState = uiState,
                    onReleasePoll = viewModel::releasePoll,
                    onCastVote = viewModel::castVote,
                    onAddGuest = viewModel::addGuest,
                    onRemoveGuest = viewModel::removeGuest,
                    onGenerateDraftTeams = viewModel::generateDraftTeams,
                    onAddGuestsAndGenerateDraftTeams = viewModel::addGuestsAndGenerateDraftTeams,
                    onBackToPoll = viewModel::backToPoll,
                    onRenameTeam = viewModel::renameDraftTeam,
                    onMoveMember = viewModel::moveMember,
                    onPublishTeams = viewModel::publishTeams,
                    onSaveSummaryDraft = viewModel::saveMatchSummaryDraft,
                    onFinalizeSummary = viewModel::finalizeAndPublishSummary,
                    onResetWeeklyCycle = viewModel::resetWeeklyCycle,
                    modifier = contentModifier
                )

                AppDestination.MATCH_SUMMARY -> MatchSummaryScreen(
                    uiState = uiState,
                    onNavigateToDraw = { viewModel.navigateTo(AppDestination.DRAW_MATCH) },
                    onSaveSummaryDraft = viewModel::saveMatchSummaryDraft,
                    onFinalizeSummary = viewModel::finalizeAndPublishSummary,
                    onResetWeeklyCycle = viewModel::resetWeeklyCycle,
                    modifier = contentModifier
                )

                AppDestination.DUES -> MensalidadesScreen(
                    uiState = uiState,
                    onUpdateDuesConfig = viewModel::updateDuesConfig,
                    onMarkCurrentMonthPaid = viewModel::markCurrentMonthPaid,
                    onMarkAdvanceMonthsPaid = viewModel::markAdvanceMonthsPaid,
                    onMarkFullYearPaid = viewModel::markFullYearPaid,
                    onReopenPlayerDues = viewModel::reopenPlayerDues,
                    onUpdateDebtorBadge = viewModel::updatePlayerDebtorBadge,
                    onUpdateWhatsapp = viewModel::updatePlayerWhatsapp,
                    onShowMessage = viewModel::showSnackbar,
                    modifier = contentModifier
                )

                AppDestination.SETTINGS -> SettingsScreen(
                    uiState = uiState,
                    onSetThemeMode = viewModel::setThemeMode,
                    onUpdateNotifications = viewModel::updateNotificationSettings,
                    onUpdateClubCrest = viewModel::updateClubCrest,
                    onResetClubCrest = viewModel::resetClubCrestToDefault,
                    onChangeMasterPassword = viewModel::changeMasterPassword,
                    modifier = contentModifier
                )
            }
        }
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text("Sair da conta?") },
            text = {
                Text(
                    if (isDirector) {
                        "Você voltará para a tela de Login da Diretoria."
                    } else {
                        "Ao sair, você voltará para a tela de Login na próxima abertura do app."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutConfirm = false
                        viewModel.logout()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentRed)
                ) {
                    Text("Sair", color = SabadouPureWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) { Text("Cancelar") }
            }
        )
    }
}

private fun iconForDestination(dest: AppDestination): ImageVector = when (dest) {
    AppDestination.HOME -> Icons.Filled.Home
    AppDestination.PLAYERS -> Icons.Filled.Groups
    AppDestination.GOALS -> Icons.Filled.SportsSoccer
    AppDestination.ASSISTS -> Icons.Filled.Handshake
    AppDestination.WINS -> Icons.Filled.EmojiEvents
    AppDestination.LOSSES -> Icons.AutoMirrored.Filled.TrendingDown
    AppDestination.DRAWS -> Icons.Filled.Scale
    AppDestination.DRAW_MATCH -> Icons.Filled.Shuffle
    AppDestination.MATCH_SUMMARY -> Icons.Filled.Description
    AppDestination.DUES -> Icons.Filled.Payments
    AppDestination.SETTINGS -> Icons.Filled.Settings
}
