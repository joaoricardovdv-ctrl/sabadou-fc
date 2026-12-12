package com.example.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SeedData
import com.example.data.model.AppDestination
import com.example.data.model.ClubConfig
import com.example.data.model.ClubHighlights
import com.example.data.model.DrawStage
import com.example.data.model.DuesConfig
import com.example.data.model.GoogleAuthAccount
import com.example.data.model.GuestParticipant
import com.example.data.model.MatchSummary
import com.example.data.model.MatchTeam
import com.example.data.model.NotificationSettings
import com.example.data.model.Player
import com.example.data.model.RankingCategory
import com.example.data.model.SessionRole
import com.example.data.model.UserSessionState
import com.example.data.model.WeeklyDrawState
import com.example.data.model.WeeklyGuestHighlight
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.remote.SupabaseApiException
import com.example.data.repository.SupabaseRepository
import com.example.domain.DuesEngine
import com.example.notifications.SabadouNotificationHelper
import com.example.ui.theme.AppThemeMode
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed class HomePopupState {
    data object None : HomePopupState()
    data class UnvotedPoll(
        val signature: String,
        val question: String,
        val confirmedCount: Int
    ) : HomePopupState()
    data class TeamsDrawnUnseen(
        val signature: String,
        val roundLabel: String,
        val playerTeamName: String?,
        val teamsCount: Int
    ) : HomePopupState()
    data class PlayerDuesPending(
        val signature: String,
        val monthLabel: String,
        val pixKey: String,
        val debtorBadge: String?
    ) : HomePopupState()
    data class DirectorDuesPending(
        val signature: String,
        val monthLabel: String,
        val pendingCount: Int,
        val totalCount: Int
    ) : HomePopupState()
}

data class SabadouUiState(
    val isReady: Boolean = false,
    val isSyncing: Boolean = false,
    val schemaMissing: Boolean = false,
    val syncError: String? = null,
    val session: UserSessionState = UserSessionState(),
    val players: List<Player> = emptyList(),
    val highlights: ClubHighlights = SeedData.initialHighlights(),
    val drawState: WeeklyDrawState = SeedData.initialDrawState(),
    val matchSummary: MatchSummary = SeedData.initialMatchSummary(),
    val clubConfig: ClubConfig = SeedData.initialClubConfig(),
    val duesConfig: DuesConfig = SeedData.initialDuesConfig(),
    val currentYearMonth: String = DuesEngine.currentYearMonth(),
    val currentDestination: AppDestination = AppDestination.HOME,
    val pendingGoogleAccount: GoogleAuthAccount? = null,
    val lockoutRemainingSeconds: Int = 0,
    val authError: String? = null,
    val snackbarMessage: String? = null
) {
    val loggedInPlayer: Player?
        get() = session.loggedInPlayerId?.let { id -> players.firstOrNull { it.id == id } }

    val availableSlots: List<Player>
        get() = players.filter { it.linkedEmail == null }

    val drawStage: DrawStage
        get() = drawState.stage

    val votes: Map<Long, Boolean>
        get() = drawState.votes

    val guests: List<GuestParticipant>
        get() = drawState.guests

    val teams: List<MatchTeam>
        get() = if (drawState.stage == DrawStage.MATCH_DAY_PUBLISHED && matchSummary.teams.isNotEmpty()) {
            matchSummary.teams
        } else {
            drawState.teams
        }

    val reserves: List<String>
        get() = drawState.reserves

    val roundGoals: Map<Long, Int>
        get() = matchSummary.playerGoals

    val roundAssists: Map<Long, Int>
        get() = matchSummary.playerAssists

    val roundGuestGoals: Map<String, Int>
        get() = matchSummary.guestGoals

    val roundGuestAssists: Map<String, Int>
        get() = matchSummary.guestAssists

    val allKnownGuests: List<GuestParticipant>
        get() = (drawState.guests + matchSummary.guestSnapshot).distinctBy { it.id }

    val pollSignature: String
        get() = "${highlights.roundLabel}|${drawState.pollQuestion}"

    val teamsSignature: String
        get() = "${highlights.roundLabel}|${teams.joinToString(",") { "${it.id}:${it.name}:${it.memberKeys.joinToString("+")}" }}"

    val pendingDuesPlayers: List<Player>
        get() = players.filter { !DuesEngine.evaluateStatus(it, currentYearMonth).isPaid }

    val paidDuesPlayers: List<Player>
        get() = players.filter { DuesEngine.evaluateStatus(it, currentYearMonth).isPaid }

    val isLoggedInPlayerDuesPending: Boolean
        get() {
            val player = loggedInPlayer ?: return false
            return !DuesEngine.evaluateStatus(player, currentYearMonth).isPaid
        }

    val duesPopupSignature: String
        get() = "${session.role.name}|$currentYearMonth"

    val activeHomePopup: HomePopupState
        get() = when (session.role) {
            SessionRole.PLAYER -> {
                val player = loggedInPlayer
                if (player == null) {
                    HomePopupState.None
                } else {
                    when {
                        drawState.stage == DrawStage.POLL_OPEN &&
                            !drawState.votes.containsKey(player.id) &&
                            session.dismissedPollSignature != pollSignature -> {
                            HomePopupState.UnvotedPoll(
                                signature = pollSignature,
                                question = drawState.pollQuestion,
                                confirmedCount = drawState.votes.count { it.value } + drawState.guests.size
                            )
                        }
                        drawState.stage == DrawStage.MATCH_DAY_PUBLISHED &&
                            teams.isNotEmpty() &&
                            session.seenTeamsSignature != teamsSignature -> {
                            val myKey = "P:${player.id}"
                            val myTeam = teams.firstOrNull { myKey in it.memberKeys }?.name
                            HomePopupState.TeamsDrawnUnseen(
                                signature = teamsSignature,
                                roundLabel = matchSummary.roundLabel,
                                playerTeamName = myTeam,
                                teamsCount = teams.size
                            )
                        }
                        isLoggedInPlayerDuesPending &&
                            session.dismissedDuesPopupSignature != duesPopupSignature -> {
                            HomePopupState.PlayerDuesPending(
                                signature = duesPopupSignature,
                                monthLabel = DuesEngine.formatMonthFullPtBr(currentYearMonth),
                                pixKey = duesConfig.pixKey,
                                debtorBadge = player.debtorBadge
                            )
                        }
                        else -> HomePopupState.None
                    }
                }
            }
            SessionRole.DIRECTOR -> {
                val pending = pendingDuesPlayers
                if (pending.isNotEmpty() &&
                    session.dismissedDuesPopupSignature != duesPopupSignature
                ) {
                    HomePopupState.DirectorDuesPending(
                        signature = duesPopupSignature,
                        monthLabel = DuesEngine.formatMonthFullPtBr(currentYearMonth),
                        pendingCount = pending.size,
                        totalCount = players.size
                    )
                } else {
                    HomePopupState.None
                }
            }
            SessionRole.NONE -> HomePopupState.None
        }
}

class SabadouViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SupabaseRepository(application)
    private val prefsRepository = UserPreferencesRepository(application)
    private val credentialManager = CredentialManager.create(application)

    private val currentDestinationFlow = MutableStateFlow(AppDestination.HOME)
    private val pendingGoogleAccountFlow = MutableStateFlow<GoogleAuthAccount?>(null)
    private val authErrorFlow = MutableStateFlow<String?>(null)
    private val snackbarFlow = MutableStateFlow<String?>(null)
    private val lockoutSecondsFlow = MutableStateFlow(0)
    private val initializedFlow = MutableStateFlow(false)
    private val isSyncingFlow = MutableStateFlow(false)

    @Suppress("UNCHECKED_CAST")
    val uiState: StateFlow<SabadouUiState> = combine(
        listOf(
            initializedFlow,
            isSyncingFlow,
            repository.schemaMissingFlow,
            repository.syncErrorFlow,
            prefsRepository.sessionStateFlow,
            repository.playersFlow,
            repository.highlightsFlow,
            repository.drawStateFlow,
            repository.matchSummaryFlow,
            repository.clubConfigFlow,
            repository.duesConfigFlow,
            currentDestinationFlow,
            pendingGoogleAccountFlow,
            lockoutSecondsFlow,
            authErrorFlow,
            snackbarFlow
        )
    ) { values ->
        SabadouUiState(
            isReady = values[0] as Boolean,
            isSyncing = values[1] as Boolean,
            schemaMissing = values[2] as Boolean,
            syncError = values[3] as String?,
            session = values[4] as UserSessionState,
            players = values[5] as List<Player>,
            highlights = values[6] as ClubHighlights,
            drawState = values[7] as WeeklyDrawState,
            matchSummary = values[8] as MatchSummary,
            clubConfig = values[9] as ClubConfig,
            duesConfig = values[10] as DuesConfig,
            currentDestination = values[11] as AppDestination,
            pendingGoogleAccount = values[12] as GoogleAuthAccount?,
            lockoutRemainingSeconds = values[13] as Int,
            authError = values[14] as String?,
            snackbarMessage = values[15] as String?
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SabadouUiState()
    )

    init {
        viewModelScope.launch {
            isSyncingFlow.value = true
            try {
                repository.initializeAndRefresh()
            } finally {
                isSyncingFlow.value = false
                initializedFlow.value = true
            }
        }

        // Foreground polling so updates from other devices appear automatically
        viewModelScope.launch {
            while (true) {
                delay(15_000L)
                if (initializedFlow.value && !isSyncingFlow.value && !uiState.value.schemaMissing) {
                    repository.refreshAll()
                }
            }
        }

        // Watch for remote unlink by Director when logged in as Player
        viewModelScope.launch {
            combine(
                initializedFlow,
                prefsRepository.sessionStateFlow,
                repository.playersFlow
            ) { ready, session, players ->
                Triple(ready, session, players)
            }.collect { (ready, session, players) ->
                if (ready && session.role == SessionRole.PLAYER && players.isNotEmpty()) {
                    val linked = players.firstOrNull { it.id == session.loggedInPlayerId }
                    if (linked == null || linked.linkedEmail == null) {
                        withContext(NonCancellable) {
                            runCatching { credentialManager.clearCredentialState(ClearCredentialStateRequest()) }
                            runCatching { Firebase.auth.signOut() }
                            prefsRepository.logout()
                        }
                        currentDestinationFlow.value = AppDestination.HOME
                        authErrorFlow.value = "Sua conta foi desconectada pela diretoria."
                    }
                }
            }
        }

        // Countdown ticker for brute-force lockout
        viewModelScope.launch {
            while (true) {
                val lockoutUntil = uiState.value.session.directorLockoutUntilMs
                val remaining = ((lockoutUntil - System.currentTimeMillis()) / 1000L).toInt()
                if (remaining > 0) {
                    lockoutSecondsFlow.value = remaining
                } else {
                    if (lockoutSecondsFlow.value > 0) {
                        lockoutSecondsFlow.value = 0
                        prefsRepository.clearDirectorLockout()
                    }
                }
                delay(1000L)
            }
        }

        // Trigger Android local notifications on newly opened poll, drawn teams, or published summary
        viewModelScope.launch {
            uiState.collect { state ->
                if (!state.isReady || state.session.role == SessionRole.NONE) return@collect
                val notif = state.session.notifications
                if (!notif.channelPush) return@collect

                val app = getApplication<Application>()
                when {
                    state.drawStage == DrawStage.POLL_OPEN && notif.notifyPollOpened -> {
                        val player = state.loggedInPlayer
                        val shouldNotify = state.session.role == SessionRole.PLAYER &&
                            player != null &&
                            !state.votes.containsKey(player.id)
                        val key = "POLL|${state.pollSignature}"
                        if (shouldNotify && state.session.notifiedEventSignature != key) {
                            SabadouNotificationHelper.showMatchdayNotification(
                                context = app,
                                notificationId = 1001,
                                title = "Convocação Aberta • Sabadou FC",
                                body = "${state.drawState.pollQuestion} Toque para votar!"
                            )
                            prefsRepository.markEventNotified(key)
                        }
                    }

                    state.drawStage == DrawStage.MATCH_DAY_PUBLISHED &&
                        state.teams.isNotEmpty() &&
                        !state.matchSummary.finalized &&
                        notif.notifyTeamsPublished -> {
                        val key = "TEAMS|${state.teamsSignature}"
                        if (state.session.notifiedEventSignature != key) {
                            val myKey = state.loggedInPlayer?.let { "P:${it.id}" }
                            val myTeam = myKey?.let { k -> state.teams.firstOrNull { k in it.memberKeys }?.name }
                            val body = if (myTeam != null) {
                                "${state.matchSummary.roundLabel} — Você está no $myTeam! Confira as escalações."
                            } else {
                                "${state.matchSummary.roundLabel} — Os times foram sorteados! Confira no app."
                            }
                            SabadouNotificationHelper.showMatchdayNotification(
                                context = app,
                                notificationId = 1002,
                                title = "Times Sorteados • Sabadou FC",
                                body = body
                            )
                            prefsRepository.markEventNotified(key)
                        }
                    }

                    state.drawStage == DrawStage.MATCH_DAY_PUBLISHED &&
                        state.matchSummary.finalized &&
                        notif.notifyPostRoundSummary -> {
                        val key = "SUMMARY|${state.matchSummary.roundLabel}|${state.highlights.topScorerOfDayId}|${state.highlights.mvpOfDayId}"
                        if (state.session.notifiedEventSignature != key) {
                            SabadouNotificationHelper.showMatchdayNotification(
                                context = app,
                                notificationId = 1003,
                                title = "Súmula Publicada • Sabadou FC",
                                body = "${state.matchSummary.roundLabel} — Rankings e destaques da semana atualizados!"
                            )
                            prefsRepository.markEventNotified(key)
                        }
                    }
                }
            }
        }
    }

    fun refreshNow() {
        viewModelScope.launch {
            isSyncingFlow.value = true
            try {
                repository.initializeAndRefresh()
                if (repository.syncErrorFlow.value == null) {
                    snackbarFlow.value = "Dados sincronizados com o Supabase!"
                }
            } finally {
                isSyncingFlow.value = false
            }
        }
    }

    private fun runSyncedAction(
        successMessage: String? = null,
        block: suspend () -> Unit
    ) {
        viewModelScope.launch {
            isSyncingFlow.value = true
            try {
                block()
                if (!successMessage.isNullOrBlank()) {
                    snackbarFlow.value = successMessage
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: SupabaseApiException) {
                Log.w("SabadouViewModel", "Supabase action failed (${e.code}): ${e.message}")
                snackbarFlow.value = repository.friendlySupabaseError(e)
            } catch (e: Exception) {
                Log.w("SabadouViewModel", "Supabase action failed: ${e.message}")
                snackbarFlow.value = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Falha ao sincronizar com o Supabase."
            } finally {
                isSyncingFlow.value = false
            }
        }
    }

    fun consumeSnackbar() {
        snackbarFlow.value = null
    }

    fun clearAuthError() {
        authErrorFlow.value = null
    }

    fun setAuthError(message: String) {
        authErrorFlow.value = message
    }

    fun navigateTo(destination: AppDestination) {
        if (destination == AppDestination.PLAYERS &&
            uiState.value.session.role != SessionRole.DIRECTOR
        ) {
            return
        }
        val state = uiState.value
        if (destination == AppDestination.DRAW_MATCH &&
            state.session.role == SessionRole.PLAYER &&
            state.drawStage == DrawStage.MATCH_DAY_PUBLISHED &&
            state.teams.isNotEmpty()
        ) {
            viewModelScope.launch {
                prefsRepository.markTeamsSeen(state.teamsSignature)
            }
        }
        currentDestinationFlow.value = destination
    }

    fun openPollFromPopup() {
        currentDestinationFlow.value = AppDestination.DRAW_MATCH
    }

    fun dismissPollPopup(signature: String) {
        viewModelScope.launch {
            prefsRepository.markPollDismissed(signature)
        }
    }

    fun openTeamsFromPopup(signature: String) {
        viewModelScope.launch {
            prefsRepository.markTeamsSeen(signature)
        }
        currentDestinationFlow.value = AppDestination.DRAW_MATCH
    }

    fun dismissTeamsPopup(signature: String) {
        viewModelScope.launch {
            prefsRepository.markTeamsSeen(signature)
        }
    }

    fun openDuesFromPopup(signature: String) {
        viewModelScope.launch {
            prefsRepository.markDuesPopupDismissed(signature)
        }
        currentDestinationFlow.value = AppDestination.DUES
    }

    fun dismissDuesPopup(signature: String) {
        viewModelScope.launch {
            prefsRepository.markDuesPopupDismissed(signature)
        }
    }

    fun showSnackbar(message: String) {
        snackbarFlow.value = message
    }

    // --- Authentication ---

    fun attemptDirectorLogin(password: String) {
        viewModelScope.launch {
            val session = uiState.value.session
            val now = System.currentTimeMillis()
            if (session.directorLockoutUntilMs > now) {
                val sec = ((session.directorLockoutUntilMs - now) / 1000L).toInt().coerceAtLeast(1)
                lockoutSecondsFlow.value = sec
                authErrorFlow.value = "Acesso bloqueado temporariamente. Aguarde ${sec}s."
                return@launch
            }

            // Refresh club config if initial load failed, so master password is up to date
            if (uiState.value.syncError != null) {
                repository.initializeAndRefresh()
            }

            if (password == uiState.value.clubConfig.masterPassword) {
                authErrorFlow.value = null
                currentDestinationFlow.value = AppDestination.HOME
                prefsRepository.loginAsDirector()
            } else {
                val nextAttempts = session.failedDirectorAttempts + 1
                if (nextAttempts >= 5) {
                    val lockoutUntil = now + 60_000L
                    prefsRepository.recordFailedDirectorAttempt(nextAttempts, lockoutUntil)
                    lockoutSecondsFlow.value = 60
                    authErrorFlow.value =
                        "5 tentativas incorretas. Acesso da Diretoria bloqueado por 60 segundos."
                } else {
                    prefsRepository.recordFailedDirectorAttempt(nextAttempts, 0L)
                    val left = 5 - nextAttempts
                    authErrorFlow.value =
                        "Senha incorreta. Restam $left tentativa(s) antes do bloqueio."
                }
            }
        }
    }

    fun onGoogleAuthenticated(account: GoogleAuthAccount) {
        authErrorFlow.value = null
        viewModelScope.launch {
            if (uiState.value.players.isEmpty()) {
                repository.initializeAndRefresh()
            }
            val alreadyLinked = uiState.value.players.firstOrNull {
                it.linkedEmail.equals(account.email, ignoreCase = true)
            }
            if (alreadyLinked != null) {
                pendingGoogleAccountFlow.value = null
                currentDestinationFlow.value = AppDestination.HOME
                prefsRepository.loginAsPlayer(alreadyLinked.id)
                snackbarFlow.value = "Bem-vindo de volta, ${alreadyLinked.name}!"
            } else {
                pendingGoogleAccountFlow.value = account
            }
        }
    }

    fun cancelPlayerClaimFlow() {
        viewModelScope.launch {
            pendingGoogleAccountFlow.value = null
            withContext(NonCancellable) {
                runCatching { credentialManager.clearCredentialState(ClearCredentialStateRequest()) }
                runCatching { Firebase.auth.signOut() }
            }
        }
    }

    fun claimPlayerSlot(playerId: Long) {
        val account = pendingGoogleAccountFlow.value ?: return
        viewModelScope.launch {
            isSyncingFlow.value = true
            try {
                val success = repository.claimPlayerProfile(playerId, account.email)
                if (success) {
                    pendingGoogleAccountFlow.value = null
                    currentDestinationFlow.value = AppDestination.HOME
                    prefsRepository.loginAsPlayer(playerId)
                    snackbarFlow.value = "Perfil vinculado com sucesso!"
                } else {
                    authErrorFlow.value = "Esta vaga já foi reivindicada."
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                authErrorFlow.value = e.localizedMessage ?: "Falha ao vincular vaga no Supabase."
            } finally {
                isSyncingFlow.value = false
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            withContext(NonCancellable) {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w("Auth", "Failed to clear credential state: ${e.message}")
                } finally {
                    runCatching { Firebase.auth.signOut() }
                    pendingGoogleAccountFlow.value = null
                    authErrorFlow.value = null
                    currentDestinationFlow.value = AppDestination.HOME
                    prefsRepository.logout()
                }
            }
        }
    }

    // --- Home & Media ---

    fun updateWeeklyHighlights(
        roundLabel: String,
        pickedTeamPhotoUri: Uri?,
        clearTeamPhoto: Boolean,
        topScorerId: Long?,
        topScorerGuest: WeeklyGuestHighlight?,
        pickedTopScorerPhotoUri: Uri?,
        clearTopScorerPhoto: Boolean,
        topAssistId: Long?,
        topAssistGuest: WeeklyGuestHighlight?,
        pickedTopAssistPhotoUri: Uri?,
        clearTopAssistPhoto: Boolean,
        mvpId: Long?,
        mvpGuest: WeeklyGuestHighlight?,
        pickedMvpPhotoUri: Uri?,
        clearMvpPhoto: Boolean
    ) {
        if (uiState.value.session.role != SessionRole.DIRECTOR) return
        runSyncedAction("Destaques da semana atualizados!") {
            repository.updateWeeklyHighlights(
                roundLabel = roundLabel,
                teamPhotoUri = pickedTeamPhotoUri,
                clearTeamPhoto = clearTeamPhoto,
                topScorerId = topScorerId,
                topScorerGuest = topScorerGuest,
                topScorerPhotoUri = pickedTopScorerPhotoUri,
                clearTopScorerPhoto = clearTopScorerPhoto,
                topAssistId = topAssistId,
                topAssistGuest = topAssistGuest,
                topAssistPhotoUri = pickedTopAssistPhotoUri,
                clearTopAssistPhoto = clearTopAssistPhoto,
                mvpId = mvpId,
                mvpGuest = mvpGuest,
                mvpPhotoUri = pickedMvpPhotoUri,
                clearMvpPhoto = clearMvpPhoto
            )
        }
    }

    fun updateClubCrest(uri: Uri) {
        if (uiState.value.session.role != SessionRole.DIRECTOR) return
        runSyncedAction("Escudo oficial atualizado!") {
            repository.updateCustomCrest(uri)
        }
    }

    fun resetClubCrestToDefault() {
        if (uiState.value.session.role != SessionRole.DIRECTOR) return
        runSyncedAction("Escudo restaurado para o padrão oficial.") {
            repository.updateCustomCrest(null)
        }
    }

    // --- Rankings Manual Edit ---

    fun adjustPlayerStat(playerId: Long, category: RankingCategory, delta: Int) {
        if (uiState.value.session.role != SessionRole.DIRECTOR) return
        runSyncedAction {
            repository.adjustPlayerStat(playerId, category, delta)
        }
    }

    // --- Squad Management (Director Only, Including Player Photos) ---

    fun addPlayer(name: String, stars: Float, pickedPhotoUri: Uri?) {
        if (uiState.value.session.role != SessionRole.DIRECTOR || name.isBlank()) return
        runSyncedAction("Jogador adicionado ao elenco!") {
            repository.addPlayer(name, stars, pickedPhotoUri)
        }
    }

    fun updatePlayerInfo(
        playerId: Long,
        name: String,
        stars: Float,
        pickedPhotoUri: Uri?,
        clearPhoto: Boolean
    ) {
        if (uiState.value.session.role != SessionRole.DIRECTOR) return
        runSyncedAction("Dados e foto do atleta atualizados.") {
            repository.updatePlayerInfo(playerId, name, stars, pickedPhotoUri, clearPhoto)
        }
    }

    fun updatePlayerPhoto(playerId: Long, uri: Uri) {
        if (uiState.value.session.role != SessionRole.DIRECTOR) return
        runSyncedAction("Foto de perfil do jogador atualizada!") {
            repository.updatePlayerPhoto(playerId, uri)
        }
    }

    fun unlinkPlayer(playerId: Long, resetStats: Boolean) {
        if (uiState.value.session.role != SessionRole.DIRECTOR) return
        val msg = if (resetStats) {
            "Vaga desconectada e estatísticas zeradas."
        } else {
            "Conta Google desvinculada da vaga."
        }
        runSyncedAction(msg) {
            repository.unlinkPlayerAccount(playerId, resetStats)
        }
    }

    // --- Weekly Draw & Match Summary ---

    fun releasePoll(question: String, yesText: String, noText: String) {
        if (uiState.value.session.role != SessionRole.DIRECTOR) return
        runSyncedAction("Convocação liberada para o elenco!") {
            repository.releasePoll(question, yesText, noText)
        }
    }

    fun castVote(playerId: Long, going: Boolean) {
        val session = uiState.value.session
        if (session.role == SessionRole.NONE) return
        if (session.role == SessionRole.PLAYER && session.loggedInPlayerId != playerId) return
        runSyncedAction {
            repository.castVote(playerId, going)
        }
    }

    fun addGuest(name: String, stars: Float) {
        if (uiState.value.session.role != SessionRole.DIRECTOR || name.isBlank()) return
        runSyncedAction("Convidado adicionado à lista.") {
            repository.addGuest(name, stars)
        }
    }

    fun removeGuest(guestId: String) {
        if (uiState.value.session.role != SessionRole.DIRECTOR) return
        runSyncedAction {
            repository.removeGuest(guestId)
        }
    }

    fun generateDraftTeams() {
        if (uiState.value.session.role != SessionRole.DIRECTOR) return
        runSyncedAction {
            val history = prefsRepository.getDrawHistorySnapshot()
            repository.generateDraftTeams(
                pairHistory = history.pairHistory,
                recentTeams = history.lastPublishedTeams,
                recentReserves = history.lastReserves
            )
        }
    }

    fun addGuestsAndGenerateDraftTeams(guestsToAdd: List<Pair<String, Float>>) {
        if (uiState.value.session.role != SessionRole.DIRECTOR || guestsToAdd.isEmpty()) return
        runSyncedAction("Convidados adicionados e times sorteados!") {
            val history = prefsRepository.getDrawHistorySnapshot()
            repository.addGuestsAndGenerateDraftTeams(
                newGuests = guestsToAdd,
                pairHistory = history.pairHistory,
                recentTeams = history.lastPublishedTeams,
                recentReserves = history.lastReserves
            )
        }
    }

    fun backToPoll() {
        if (uiState.value.session.role != SessionRole.DIRECTOR) return
        runSyncedAction {
            repository.backToPoll()
        }
    }

    fun renameDraftTeam(teamId: String, newName: String) {
        if (uiState.value.session.role != SessionRole.DIRECTOR) return
        runSyncedAction {
            repository.renameDraftTeam(teamId, newName)
        }
    }

    fun moveMember(memberKey: String, targetTeamId: String?) {
        if (uiState.value.session.role != SessionRole.DIRECTOR) return
        runSyncedAction {
            repository.moveMemberBetweenTargets(memberKey, targetTeamId)
        }
    }

    fun publishTeams() {
        if (uiState.value.session.role != SessionRole.DIRECTOR) return
        runSyncedAction("Times lançados! Súmula da rodada pronta.") {
            val published = repository.publishTeams()
            if (published != null) {
                prefsRepository.recordPublishedDraw(published.teams, published.reserves)
            }
        }
    }

    fun saveMatchSummaryDraft(
        teams: List<MatchTeam>,
        goals: Map<Long, Int>,
        assists: Map<Long, Int>,
        guestGoals: Map<String, Int> = emptyMap(),
        guestAssists: Map<String, Int> = emptyMap()
    ) {
        if (uiState.value.session.role != SessionRole.DIRECTOR) return
        runSyncedAction("Alterações salvas no Supabase. Súmula travada.") {
            repository.saveMatchSummaryDraft(teams, goals, assists, guestGoals, guestAssists)
        }
    }

    fun finalizeAndPublishSummary(
        teams: List<MatchTeam>,
        goals: Map<Long, Int>,
        assists: Map<Long, Int>,
        guestGoals: Map<String, Int> = emptyMap(),
        guestAssists: Map<String, Int> = emptyMap()
    ) {
        if (uiState.value.session.role != SessionRole.DIRECTOR) return
        runSyncedAction("Súmula publicada! Rankings e Home atualizados.") {
            repository.finalizeAndPublishSummary(teams, goals, assists, guestGoals, guestAssists)
        }
    }

    fun resetWeeklyCycle() {
        if (uiState.value.session.role != SessionRole.DIRECTOR) return
        runSyncedAction("Ciclo semanal encerrado. Pronto para próxima pelada!") {
            repository.resetWeeklyCycle()
        }
    }

    // --- Settings ---

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            prefsRepository.setThemeMode(mode)
        }
    }

    fun updateNotificationSettings(settings: NotificationSettings) {
        viewModelScope.launch {
            prefsRepository.updateNotificationSettings(settings)
        }
    }

    fun changeMasterPassword(currentPwd: String, newPwd: String): Boolean {
        if (uiState.value.session.role != SessionRole.DIRECTOR) return false
        if (currentPwd != uiState.value.clubConfig.masterPassword || newPwd.length < 4) {
            return false
        }
        runSyncedAction("Senha mestra alterada com sucesso!") {
            repository.updateMasterPassword(newPwd)
        }
        return true
    }

    // --- Mensalidades ---

    fun updateDuesConfig(
        title: String,
        description: String,
        pixKey: String,
        billingMessageTemplate: String
    ) {
        if (uiState.value.session.role != SessionRole.DIRECTOR) return
        runSyncedAction("Aviso e Chave Pix atualizados!") {
            repository.updateDuesConfig(title, description, pixKey, billingMessageTemplate)
        }
    }

    fun markCurrentMonthPaid(playerId: Long) {
        if (uiState.value.session.role != SessionRole.DIRECTOR) return
        val ym = uiState.value.currentYearMonth
        runSyncedAction("Mês atual marcado como pago!") {
            repository.updatePlayerDuesPayment(
                playerId = playerId,
                paidUntilMonth = ym,
                planType = DuesEngine.PLAN_MENSAL,
                clearDebtorBadge = true
            )
        }
    }

    fun markAdvanceMonthsPaid(playerId: Long, monthsCount: Int) {
        if (uiState.value.session.role != SessionRole.DIRECTOR) return
        val ym = uiState.value.currentYearMonth
        val targetYm = DuesEngine.computePaidUntilForAdvanceMonths(ym, monthsCount)
        val plan = if (monthsCount >= 12) DuesEngine.PLAN_ANUAL else DuesEngine.PLAN_ADIANTADO
        runSyncedAction("Adiantado quitado até ${DuesEngine.formatMonthShortPtBr(targetYm)}!") {
            repository.updatePlayerDuesPayment(
                playerId = playerId,
                paidUntilMonth = targetYm,
                planType = plan,
                clearDebtorBadge = true
            )
        }
    }

    fun markFullYearPaid(playerId: Long) {
        if (uiState.value.session.role != SessionRole.DIRECTOR) return
        val ym = uiState.value.currentYearMonth
        val targetYm = DuesEngine.computePaidUntilForFullYear(ym)
        runSyncedAction("Plano Anual quitado até ${DuesEngine.formatMonthShortPtBr(targetYm)}!") {
            repository.updatePlayerDuesPayment(
                playerId = playerId,
                paidUntilMonth = targetYm,
                planType = DuesEngine.PLAN_ANUAL,
                clearDebtorBadge = true
            )
        }
    }

    fun reopenPlayerDues(playerId: Long) {
        if (uiState.value.session.role != SessionRole.DIRECTOR) return
        runSyncedAction("Pendência reaberta para este mês.") {
            repository.updatePlayerDuesPayment(
                playerId = playerId,
                paidUntilMonth = null,
                planType = DuesEngine.PLAN_MENSAL,
                clearDebtorBadge = false
            )
        }
    }

    fun updatePlayerDebtorBadge(playerId: Long, badge: String?) {
        if (uiState.value.session.role != SessionRole.DIRECTOR) return
        val msg = if (badge.isNullOrBlank()) "Selo de pendência removido." else "Selo \"$badge\" salvo!"
        runSyncedAction(msg) {
            repository.updatePlayerDebtorBadge(playerId, badge)
        }
    }

    fun updatePlayerWhatsapp(playerId: Long, whatsapp: String?) {
        if (uiState.value.session.role != SessionRole.DIRECTOR) return
        runSyncedAction("WhatsApp do atleta salvo!") {
            repository.updatePlayerWhatsapp(playerId, whatsapp)
        }
    }
}
