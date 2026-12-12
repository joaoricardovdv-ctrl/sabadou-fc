package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.data.local.SeedData
import com.example.data.model.ClubConfig
import com.example.data.model.ClubHighlights
import com.example.data.model.DrawStage
import com.example.data.model.DuesConfig
import com.example.data.model.GuestParticipant
import com.example.data.model.MatchSummary
import com.example.data.model.MatchTeam
import com.example.data.model.Player
import com.example.data.model.RankingCategory
import com.example.data.model.WeeklyDrawState
import com.example.data.model.WeeklyGuestHighlight
import com.example.data.remote.SupabaseApiException
import com.example.data.remote.SupabaseClient
import com.example.domain.TeamDrawEngine
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.util.UUID

class SupabaseRepository(context: Context) {

    private val client = SupabaseClient(context)
    private val drawMutex = Mutex()

    private val _playersFlow = MutableStateFlow<List<Player>>(emptyList())
    val playersFlow: StateFlow<List<Player>> = _playersFlow.asStateFlow()

    private val _highlightsFlow = MutableStateFlow(SeedData.initialHighlights())
    val highlightsFlow: StateFlow<ClubHighlights> = _highlightsFlow.asStateFlow()

    private val _drawStateFlow = MutableStateFlow(SeedData.initialDrawState())
    val drawStateFlow: StateFlow<WeeklyDrawState> = _drawStateFlow.asStateFlow()

    private val _matchSummaryFlow = MutableStateFlow(SeedData.initialMatchSummary())
    val matchSummaryFlow: StateFlow<MatchSummary> = _matchSummaryFlow.asStateFlow()

    private val _clubConfigFlow = MutableStateFlow(SeedData.initialClubConfig())
    val clubConfigFlow: StateFlow<ClubConfig> = _clubConfigFlow.asStateFlow()

    private val _duesConfigFlow = MutableStateFlow(SeedData.initialDuesConfig())
    val duesConfigFlow: StateFlow<DuesConfig> = _duesConfigFlow.asStateFlow()

    private val _syncErrorFlow = MutableStateFlow<String?>(null)
    val syncErrorFlow: StateFlow<String?> = _syncErrorFlow.asStateFlow()

    private val _schemaMissingFlow = MutableStateFlow(false)
    val schemaMissingFlow: StateFlow<Boolean> = _schemaMissingFlow.asStateFlow()

    suspend fun initializeAndRefresh() {
        try {
            refreshAllInternal(seedIfEmpty = true)
            _schemaMissingFlow.value = false
            _syncErrorFlow.value = null
        } catch (e: SupabaseApiException) {
            handleSupabaseException("Init", e)
        } catch (e: Exception) {
            Log.w("SupabaseRepo", "Init network unavailable: ${e.message}")
            if (_playersFlow.value.isEmpty()) {
                _playersFlow.value = SeedData.initialPlayers()
            }
            _syncErrorFlow.value = "Sem conexão com o Supabase. Verifique a internet e tente atualizar."
        }
    }

    suspend fun refreshAll() {
        if (_schemaMissingFlow.value) return
        try {
            refreshAllInternal(seedIfEmpty = false)
            _schemaMissingFlow.value = false
            _syncErrorFlow.value = null
        } catch (e: SupabaseApiException) {
            handleSupabaseException("Refresh", e)
        } catch (e: Exception) {
            Log.w("SupabaseRepo", "Refresh network unavailable: ${e.message}")
            _syncErrorFlow.value = "Erro ao sincronizar com o Supabase."
        }
    }

    private fun handleSupabaseException(stage: String, e: SupabaseApiException) {
        val missing = isSchemaMissing(e)
        _schemaMissingFlow.value = missing
        if (missing) {
            Log.w("SupabaseRepo", "$stage: tabelas pelada_* ainda não criadas no Supabase (PGRST205).")
            if (_playersFlow.value.isEmpty()) {
                _playersFlow.value = SeedData.initialPlayers()
            }
        } else {
            Log.w("SupabaseRepo", "$stage failed (${e.code}): ${e.message}")
        }
        _syncErrorFlow.value = friendlySupabaseError(e)
    }

    private fun isSchemaMissing(e: SupabaseApiException): Boolean =
        e.code == 404 || e.message.contains("PGRST205")

    private suspend fun refreshAllInternal(seedIfEmpty: Boolean) = coroutineScope {
        val playersDef = async { client.fetchPlayers() }
        val highlightsDef = async { client.fetchHighlights() }
        val drawDef = async { client.fetchDrawState() }
        val summaryDef = async { client.fetchMatchSummary() }
        val configDef = async { client.fetchClubConfig() }
        val duesConfigDef = async {
            runCatching { client.fetchDuesConfig() }.getOrNull()
        }

        var players = playersDef.await()
        var highlights = highlightsDef.await()
        var draw = drawDef.await()
        var summary = summaryDef.await()
        var config = configDef.await()
        var duesConfig = duesConfigDef.await()

        if (seedIfEmpty) {
            if (players.isEmpty()) {
                client.insertPlayersBatch(SeedData.initialPlayers())
                players = client.fetchPlayers()
            }
            if (highlights == null) {
                val seedH = SeedData.initialHighlights()
                client.upsertHighlights(seedH)
                highlights = seedH
            }
            if (draw == null) {
                val seedD = SeedData.initialDrawState()
                client.upsertDrawState(seedD)
                draw = seedD
            }
            if (summary == null) {
                val seedS = SeedData.initialMatchSummary()
                client.upsertMatchSummary(seedS)
                summary = seedS
            }
            if (config == null) {
                val seedC = SeedData.initialClubConfig()
                client.upsertClubConfig(seedC)
                config = seedC
            }
            if (duesConfig == null) {
                val seedDues = SeedData.initialDuesConfig()
                runCatching { client.upsertDuesConfig(seedDues) }
                duesConfig = seedDues
            }
        }

        _playersFlow.value = players
        highlights?.let { _highlightsFlow.value = it }
        draw?.let { _drawStateFlow.value = it }
        summary?.let { _matchSummaryFlow.value = it }
        config?.let { _clubConfigFlow.value = it }
        duesConfig?.let { _duesConfigFlow.value = it }
    }

    fun friendlySupabaseError(e: SupabaseApiException): String {
        return when {
            isSchemaMissing(e) ->
                "Tabelas pelada_* ainda não criadas no Supabase. Copie e execute o SQL no SQL Editor do Supabase."
            e.code == 401 || e.code == 403 ->
                "Acesso bloqueado pelas políticas RLS do Supabase. Execute o script SQL completo."
            else -> "Erro no Supabase (${e.code}). Tente novamente."
        }
    }

    suspend fun uploadImageToBucket(uri: Uri, folder: String, prefix: String): String {
        return client.uploadImage(uri, folder, prefix)
    }

    // --- JOGADORES ---

    suspend fun claimPlayerProfile(playerId: Long, email: String): Boolean {
        val latest = client.fetchPlayers()
        _playersFlow.value = latest
        val target = latest.firstOrNull { it.id == playerId } ?: return false
        if (target.linkedEmail != null) return false

        client.patchPlayer(
            playerId,
            JSONObject().put("email_vinculado", email)
        )
        _playersFlow.value = client.fetchPlayers()
        return true
    }

    suspend fun addPlayer(name: String, stars: Float, photoUri: Uri?) {
        val uploadedUrl = photoUri?.let {
            uploadImageToBucket(it, "jogadores", "player_new")
        }
        client.createPlayer(name, stars.coerceIn(1.0f, 5.0f), uploadedUrl)
        _playersFlow.value = client.fetchPlayers()
    }

    suspend fun updatePlayerInfo(
        playerId: Long,
        newName: String,
        newStars: Float,
        photoUri: Uri?,
        clearPhoto: Boolean
    ) {
        val current = _playersFlow.value.firstOrNull { it.id == playerId } ?: return
        val uploadedUrl = photoUri?.let {
            uploadImageToBucket(it, "jogadores", "player_$playerId")
        }
        val fields = JSONObject().apply {
            put("nome", newName.trim().ifEmpty { current.name })
            put("estrelas", newStars.coerceIn(1.0f, 5.0f).toDouble())
            when {
                clearPhoto -> put("foto_url", JSONObject.NULL)
                uploadedUrl != null -> put("foto_url", uploadedUrl)
            }
        }
        client.patchPlayer(playerId, fields)
        _playersFlow.value = client.fetchPlayers()
    }

    suspend fun updatePlayerPhoto(playerId: Long, photoUri: Uri) {
        val uploadedUrl = uploadImageToBucket(photoUri, "jogadores", "player_$playerId")
        client.patchPlayer(playerId, JSONObject().put("foto_url", uploadedUrl))
        _playersFlow.value = client.fetchPlayers()
    }

    suspend fun unlinkPlayerAccount(playerId: Long, resetStats: Boolean) {
        val fields = JSONObject().apply {
            put("email_vinculado", JSONObject.NULL)
            if (resetStats) {
                put("gols", 0)
                put("assistencias", 0)
                put("vitorias", 0)
                put("empates", 0)
                put("derrotas", 0)
            }
        }
        client.patchPlayer(playerId, fields)
        _playersFlow.value = client.fetchPlayers()
    }

    suspend fun adjustPlayerStat(playerId: Long, category: RankingCategory, delta: Int) {
        val player = _playersFlow.value.firstOrNull { it.id == playerId } ?: return
        val column = when (category) {
            RankingCategory.GOALS -> "gols"
            RankingCategory.ASSISTS -> "assistencias"
            RankingCategory.WINS -> "vitorias"
            RankingCategory.DRAWS -> "empates"
            RankingCategory.LOSSES -> "derrotas"
        }
        val nextValue = (TeamDrawEngine.valueForCategory(player, category) + delta).coerceAtLeast(0)
        client.patchPlayer(playerId, JSONObject().put(column, nextValue))
        _playersFlow.value = client.fetchPlayers()
    }

    // --- DESTAQUES DA SEMANA ---

    suspend fun updateWeeklyHighlights(
        roundLabel: String,
        teamPhotoUri: Uri?,
        clearTeamPhoto: Boolean,
        topScorerId: Long?,
        topScorerGuest: WeeklyGuestHighlight?,
        topScorerPhotoUri: Uri?,
        clearTopScorerPhoto: Boolean,
        topAssistId: Long?,
        topAssistGuest: WeeklyGuestHighlight?,
        topAssistPhotoUri: Uri?,
        clearTopAssistPhoto: Boolean,
        mvpId: Long?,
        mvpGuest: WeeklyGuestHighlight?,
        mvpPhotoUri: Uri?,
        clearMvpPhoto: Boolean
    ) {
        val current = client.fetchHighlights() ?: _highlightsFlow.value

        val teamUrl = teamPhotoUri?.let { uploadImageToBucket(it, "destaques", "time_semana") }
        val scorerUrl = topScorerPhotoUri?.let { uploadImageToBucket(it, "destaques", "artilheiro") }
        val assistUrl = topAssistPhotoUri?.let { uploadImageToBucket(it, "destaques", "assistencia") }
        val mvpUrl = mvpPhotoUri?.let { uploadImageToBucket(it, "destaques", "craque") }

        val updated = current.copy(
            roundLabel = roundLabel.trim().ifEmpty { current.roundLabel },
            teamOfTheWeekPhotoUrl = when {
                clearTeamPhoto -> null
                teamUrl != null -> teamUrl
                else -> current.teamOfTheWeekPhotoUrl
            },
            topScorerOfDayId = if (topScorerGuest != null) null else topScorerId,
            topScorerPhotoUrl = when {
                clearTopScorerPhoto -> null
                scorerUrl != null -> scorerUrl
                else -> current.topScorerPhotoUrl
            },
            topAssistOfDayId = if (topAssistGuest != null) null else topAssistId,
            topAssistPhotoUrl = when {
                clearTopAssistPhoto -> null
                assistUrl != null -> assistUrl
                else -> current.topAssistPhotoUrl
            },
            mvpOfDayId = if (mvpGuest != null) null else mvpId,
            mvpPhotoUrl = when {
                clearMvpPhoto -> null
                mvpUrl != null -> mvpUrl
                else -> current.mvpPhotoUrl
            }
        )
        client.upsertHighlights(updated)
        _highlightsFlow.value = updated

        val currentSummary = client.fetchMatchSummary() ?: _matchSummaryFlow.value
        val updatedSummary = currentSummary.copy(
            topScorerGuest = topScorerGuest,
            topAssistGuest = topAssistGuest,
            mvpGuest = mvpGuest
        )
        client.upsertMatchSummary(updatedSummary)
        _matchSummaryFlow.value = updatedSummary
    }

    // --- CONFIG DO CLUBE ---

    suspend fun updateCustomCrest(crestUri: Uri?) {
        val current = client.fetchClubConfig() ?: _clubConfigFlow.value
        val uploadedUrl = crestUri?.let { uploadImageToBucket(it, "identidade", "escudo") }
        val updated = current.copy(customCrestUrl = uploadedUrl)
        client.upsertClubConfig(updated)
        _clubConfigFlow.value = updated
    }

    suspend fun updateMasterPassword(newPassword: String) {
        val current = client.fetchClubConfig() ?: _clubConfigFlow.value
        val updated = current.copy(masterPassword = newPassword)
        client.upsertClubConfig(updated)
        _clubConfigFlow.value = updated
    }

    // --- MENSALIDADES ---

    suspend fun updateDuesConfig(
        title: String,
        description: String,
        pixKey: String,
        billingMessageTemplate: String
    ) {
        val current = runCatching { client.fetchDuesConfig() }.getOrNull() ?: _duesConfigFlow.value
        val updated = current.copy(
            title = title.trim().ifEmpty { current.title },
            description = description.trim(),
            pixKey = pixKey.trim(),
            billingMessageTemplate = billingMessageTemplate.trim().ifEmpty { current.billingMessageTemplate }
        )
        client.upsertDuesConfig(updated)
        _duesConfigFlow.value = updated
    }

    suspend fun updatePlayerDuesPayment(
        playerId: Long,
        paidUntilMonth: String?,
        planType: String,
        clearDebtorBadge: Boolean
    ) {
        val fields = JSONObject().apply {
            put("pago_ate_mes", paidUntilMonth ?: JSONObject.NULL)
            put("tipo_plano", planType)
            if (clearDebtorBadge) {
                put("badge_devedor", JSONObject.NULL)
            }
        }
        client.patchPlayer(playerId, fields)
        _playersFlow.value = client.fetchPlayers()
    }

    suspend fun updatePlayerDebtorBadge(playerId: Long, badge: String?) {
        val cleanBadge = badge?.trim()?.takeIf { it.isNotEmpty() }
        client.patchPlayer(
            playerId,
            JSONObject().put("badge_devedor", cleanBadge ?: JSONObject.NULL)
        )
        _playersFlow.value = client.fetchPlayers()
    }

    suspend fun updatePlayerWhatsapp(playerId: Long, whatsapp: String?) {
        val cleanPhone = whatsapp?.trim()?.takeIf { it.isNotEmpty() }
        client.patchPlayer(
            playerId,
            JSONObject().put("whatsapp", cleanPhone ?: JSONObject.NULL)
        )
        _playersFlow.value = client.fetchPlayers()
    }

    // --- SORTEIO & SÚMULA ---

    suspend fun releasePoll(question: String, yesLabel: String, noLabel: String) = drawMutex.withLock {
        val prevSummary = _matchSummaryFlow.value
        val newDraw = WeeklyDrawState(
            id = 1,
            stage = DrawStage.POLL_OPEN,
            pollQuestion = question.trim().ifEmpty { "Sabadou às 16h — Quem vai?" },
            yesButtonText = yesLabel.trim().ifEmpty { "Sim" },
            noButtonText = noLabel.trim().ifEmpty { "Não" }
        )
        val freshSummary = MatchSummary(
            id = 1L,
            sorteioId = 1,
            roundLabel = _highlightsFlow.value.roundLabel,
            teams = emptyList(),
            playerGoals = emptyMap(),
            playerAssists = emptyMap(),
            guestGoals = emptyMap(),
            guestAssists = emptyMap(),
            guestSnapshot = emptyList(),
            topScorerGuest = prevSummary.topScorerGuest,
            topAssistGuest = prevSummary.topAssistGuest,
            mvpGuest = prevSummary.mvpGuest,
            finalized = false
        )
        client.upsertDrawState(newDraw)
        client.upsertMatchSummary(freshSummary)
        _drawStateFlow.value = newDraw
        _matchSummaryFlow.value = freshSummary
    }

    suspend fun castVote(playerId: Long, going: Boolean) = drawMutex.withLock {
        val current = client.fetchDrawState() ?: _drawStateFlow.value
        if (current.stage != DrawStage.POLL_OPEN) return@withLock
        val nextVotes = current.votes.toMutableMap().apply { this[playerId] = going }
        val updated = current.copy(votes = nextVotes)
        client.upsertDrawState(updated)
        _drawStateFlow.value = updated
    }

    suspend fun addGuest(name: String, stars: Float) = drawMutex.withLock {
        val current = client.fetchDrawState() ?: _drawStateFlow.value
        val nextGuests = current.guests + GuestParticipant(
            id = UUID.randomUUID().toString().take(8),
            name = name.trim(),
            stars = stars.coerceIn(1.0f, 5.0f)
        )
        val updated = current.copy(guests = nextGuests)
        client.upsertDrawState(updated)
        _drawStateFlow.value = updated
    }

    suspend fun removeGuest(guestId: String) = drawMutex.withLock {
        val current = client.fetchDrawState() ?: _drawStateFlow.value
        val updated = current.copy(guests = current.guests.filterNot { it.id == guestId })
        client.upsertDrawState(updated)
        _drawStateFlow.value = updated
    }

    suspend fun generateDraftTeams(
        pairHistory: Map<String, Int> = emptyMap(),
        recentTeams: List<MatchTeam> = emptyList(),
        recentReserves: Set<String> = emptySet()
    ) = drawMutex.withLock {
        val players = client.fetchPlayers()
        _playersFlow.value = players
        val current = client.fetchDrawState() ?: _drawStateFlow.value
        val confirmedPlayers = players.filter { current.votes[it.id] == true }

        // Combine any currently displayed draft with previous published teams so "Refazer" always varies
        val combinedRecentTeams = buildList {
            addAll(recentTeams)
            if (current.stage == DrawStage.DRAFT_TEAMS && current.teams.isNotEmpty()) {
                addAll(current.teams)
            }
        }
        val combinedRecentReserves = if (current.stage == DrawStage.DRAFT_TEAMS && current.reserves.isNotEmpty()) {
            current.reserves.toSet()
        } else {
            recentReserves
        }

        val result = TeamDrawEngine.generateBalancedTeams(
            confirmedPlayers = confirmedPlayers,
            guests = current.guests,
            pairHistory = pairHistory,
            recentTeams = combinedRecentTeams,
            recentReserves = combinedRecentReserves
        )
        val updated = current.copy(
            stage = DrawStage.DRAFT_TEAMS,
            teams = result.teams,
            reserves = result.reserves
        )
        client.upsertDrawState(updated)
        _drawStateFlow.value = updated
    }

    suspend fun addGuestsAndGenerateDraftTeams(
        newGuests: List<Pair<String, Float>>,
        pairHistory: Map<String, Int> = emptyMap(),
        recentTeams: List<MatchTeam> = emptyList(),
        recentReserves: Set<String> = emptySet()
    ) = drawMutex.withLock {
        val players = client.fetchPlayers()
        _playersFlow.value = players
        val current = client.fetchDrawState() ?: _drawStateFlow.value
        val createdGuests = newGuests.mapIndexed { idx, (rawName, rawStars) ->
            val cleanName = rawName.trim().ifEmpty { "Convidado ${current.guests.size + idx + 1}" }
            GuestParticipant(
                id = UUID.randomUUID().toString().take(8),
                name = cleanName,
                stars = rawStars.coerceIn(1.0f, 5.0f)
            )
        }
        val allGuests = current.guests + createdGuests
        val confirmedPlayers = players.filter { current.votes[it.id] == true }

        val result = TeamDrawEngine.generateBalancedTeams(
            confirmedPlayers = confirmedPlayers,
            guests = allGuests,
            pairHistory = pairHistory,
            recentTeams = recentTeams,
            recentReserves = recentReserves
        )
        val updated = current.copy(
            stage = DrawStage.DRAFT_TEAMS,
            guests = allGuests,
            teams = result.teams,
            reserves = result.reserves
        )
        client.upsertDrawState(updated)
        _drawStateFlow.value = updated
    }

    suspend fun backToPoll() = drawMutex.withLock {
        val current = client.fetchDrawState() ?: _drawStateFlow.value
        val updated = current.copy(stage = DrawStage.POLL_OPEN)
        client.upsertDrawState(updated)
        _drawStateFlow.value = updated
    }

    suspend fun renameDraftTeam(teamId: String, newName: String) = drawMutex.withLock {
        val current = client.fetchDrawState() ?: _drawStateFlow.value
        val updatedTeams = current.teams.map {
            if (it.id == teamId) it.copy(name = newName.trim().ifEmpty { it.name }) else it
        }
        val updated = current.copy(teams = updatedTeams)
        client.upsertDrawState(updated)
        _drawStateFlow.value = updated
    }

    suspend fun moveMemberBetweenTargets(memberKey: String, targetTeamId: String?) = drawMutex.withLock {
        val current = client.fetchDrawState() ?: _drawStateFlow.value
        val teams = current.teams.map { team ->
            team.copy(memberKeys = team.memberKeys.filterNot { it == memberKey })
        }.toMutableList()
        val reserves = current.reserves.filterNot { it == memberKey }.toMutableList()

        if (targetTeamId == null) {
            reserves.add(memberKey)
        } else {
            val idx = teams.indexOfFirst { it.id == targetTeamId }
            if (idx != -1) {
                val target = teams[idx]
                teams[idx] = target.copy(memberKeys = target.memberKeys + memberKey)
            } else {
                reserves.add(memberKey)
            }
        }

        val updated = current.copy(teams = teams, reserves = reserves)
        client.upsertDrawState(updated)
        _drawStateFlow.value = updated
    }

    suspend fun publishTeams(): WeeklyDrawState? = drawMutex.withLock {
        val currentDraw = client.fetchDrawState() ?: _drawStateFlow.value
        if (currentDraw.teams.isEmpty()) return@withLock null
        val prevSummary = _matchSummaryFlow.value
        val updatedDraw = currentDraw.copy(stage = DrawStage.MATCH_DAY_PUBLISHED)
        val updatedSummary = MatchSummary(
            id = 1L,
            sorteioId = 1,
            roundLabel = _highlightsFlow.value.roundLabel,
            teams = updatedDraw.teams,
            playerGoals = emptyMap(),
            playerAssists = emptyMap(),
            guestGoals = emptyMap(),
            guestAssists = emptyMap(),
            guestSnapshot = updatedDraw.guests,
            topScorerGuest = prevSummary.topScorerGuest,
            topAssistGuest = prevSummary.topAssistGuest,
            mvpGuest = prevSummary.mvpGuest,
            finalized = false
        )
        client.upsertDrawState(updatedDraw)
        client.upsertMatchSummary(updatedSummary)
        _drawStateFlow.value = updatedDraw
        _matchSummaryFlow.value = updatedSummary
        updatedDraw
    }

    suspend fun saveMatchSummaryDraft(
        updatedTeams: List<MatchTeam>,
        playerGoals: Map<Long, Int>,
        playerAssists: Map<Long, Int>,
        guestGoals: Map<String, Int> = emptyMap(),
        guestAssists: Map<String, Int> = emptyMap()
    ) {
        val currentSummary = client.fetchMatchSummary() ?: _matchSummaryFlow.value
        val currentGuests = _drawStateFlow.value.guests.ifEmpty { currentSummary.guestSnapshot }
        val updatedSummary = currentSummary.copy(
            teams = updatedTeams,
            playerGoals = playerGoals,
            playerAssists = playerAssists,
            guestGoals = guestGoals.filterValues { it > 0 },
            guestAssists = guestAssists.filterValues { it > 0 },
            guestSnapshot = currentGuests
        )
        val currentDraw = _drawStateFlow.value.copy(teams = updatedTeams)
        client.upsertMatchSummary(updatedSummary)
        client.upsertDrawState(currentDraw)
        _matchSummaryFlow.value = updatedSummary
        _drawStateFlow.value = currentDraw
    }

    suspend fun finalizeAndPublishSummary(
        updatedTeams: List<MatchTeam>,
        playerGoals: Map<Long, Int>,
        playerAssists: Map<Long, Int>,
        guestGoals: Map<String, Int> = emptyMap(),
        guestAssists: Map<String, Int> = emptyMap()
    ) {
        val currentSummary = client.fetchMatchSummary() ?: _matchSummaryFlow.value
        if (currentSummary.finalized) return

        val players = client.fetchPlayers().associateBy { it.id }.toMutableMap()
        val touchedIds = mutableSetOf<Long>()

        // ONLY regular players ("P:<id>") accumulate annual W/D/L, goals and assists in pelada_jogadores.
        // Guests ("G:<id>") are strictly excluded from general season rankings!
        updatedTeams.forEach { team ->
            team.memberKeys.forEach { key ->
                if (key.startsWith("P:")) {
                    val pId = key.removePrefix("P:").toLongOrNull()
                    val player = pId?.let { players[it] }
                    if (player != null && (team.wins > 0 || team.draws > 0 || team.losses > 0)) {
                        players[pId] = player.copy(
                            wins = player.wins + team.wins,
                            draws = player.draws + team.draws,
                            losses = player.losses + team.losses
                        )
                        touchedIds.add(pId)
                    }
                }
            }
        }

        playerGoals.forEach { (pId, goals) ->
            val player = players[pId]
            if (player != null && goals > 0) {
                players[pId] = player.copy(goals = player.goals + goals)
                touchedIds.add(pId)
            }
        }
        playerAssists.forEach { (pId, assists) ->
            val player = players[pId]
            if (player != null && assists > 0) {
                players[pId] = player.copy(assists = player.assists + assists)
                touchedIds.add(pId)
            }
        }

        // Persist updated general stats ONLY for regular club players
        touchedIds.forEach { pId ->
            val p = players[pId] ?: return@forEach
            client.patchPlayer(
                pId,
                JSONObject().apply {
                    put("gols", p.goals)
                    put("assistencias", p.assists)
                    put("vitorias", p.wins)
                    put("empates", p.draws)
                    put("derrotas", p.losses)
                }
            )
        }

        val cleanGuestGoals = guestGoals.filterValues { it > 0 }
        val cleanGuestAssists = guestAssists.filterValues { it > 0 }
        val guestsMap = (_drawStateFlow.value.guests + currentSummary.guestSnapshot).associateBy { it.id }

        // Determine Top Scorer of the Week across BOTH regular players and guests
        val bestRegularScorer = playerGoals.entries.filter { it.value > 0 }.maxByOrNull { it.value }
        val bestGuestScorer = cleanGuestGoals.entries.maxByOrNull { it.value }

        val (resolvedScorerId, resolvedScorerGuest) = when {
            bestGuestScorer != null && (bestRegularScorer == null || bestGuestScorer.value > bestRegularScorer.value) -> {
                val g = guestsMap[bestGuestScorer.key]
                val hl = WeeklyGuestHighlight(
                    guestId = bestGuestScorer.key,
                    name = g?.name ?: "Convidado",
                    stars = g?.stars ?: 3.0f,
                    goalsInRound = bestGuestScorer.value,
                    assistsInRound = cleanGuestAssists[bestGuestScorer.key] ?: 0
                )
                null to hl
            }
            bestRegularScorer != null -> bestRegularScorer.key to null
            else -> null to currentSummary.topScorerGuest
        }

        // Determine Top Assist of the Week across BOTH regular players and guests
        val bestRegularAssist = playerAssists.entries.filter { it.value > 0 }.maxByOrNull { it.value }
        val bestGuestAssist = cleanGuestAssists.entries.maxByOrNull { it.value }

        val (resolvedAssistId, resolvedAssistGuest) = when {
            bestGuestAssist != null && (bestRegularAssist == null || bestGuestAssist.value > bestRegularAssist.value) -> {
                val g = guestsMap[bestGuestAssist.key]
                val hl = WeeklyGuestHighlight(
                    guestId = bestGuestAssist.key,
                    name = g?.name ?: "Convidado",
                    stars = g?.stars ?: 3.0f,
                    goalsInRound = cleanGuestGoals[bestGuestAssist.key] ?: 0,
                    assistsInRound = bestGuestAssist.value
                )
                null to hl
            }
            bestRegularAssist != null -> bestRegularAssist.key to null
            else -> null to currentSummary.topAssistGuest
        }

        val currentHighlights = client.fetchHighlights() ?: _highlightsFlow.value
        val updatedHighlights = currentHighlights.copy(
            topScorerOfDayId = if (resolvedScorerGuest != null) null else (resolvedScorerId ?: currentHighlights.topScorerOfDayId),
            topAssistOfDayId = if (resolvedAssistGuest != null) null else (resolvedAssistId ?: currentHighlights.topAssistOfDayId)
        )
        client.upsertHighlights(updatedHighlights)

        val publishedSummary = currentSummary.copy(
            teams = updatedTeams,
            playerGoals = playerGoals,
            playerAssists = playerAssists,
            guestGoals = cleanGuestGoals,
            guestAssists = cleanGuestAssists,
            guestSnapshot = guestsMap.values.toList(),
            topScorerGuest = if (resolvedScorerId != null) null else resolvedScorerGuest,
            topAssistGuest = if (resolvedAssistId != null) null else resolvedAssistGuest,
            finalized = true
        )
        val updatedDraw = _drawStateFlow.value.copy(teams = updatedTeams)
        client.upsertMatchSummary(publishedSummary)
        client.upsertDrawState(updatedDraw)

        _playersFlow.value = client.fetchPlayers()
        _highlightsFlow.value = updatedHighlights
        _matchSummaryFlow.value = publishedSummary
        _drawStateFlow.value = updatedDraw
    }

    suspend fun resetWeeklyCycle() {
        val currentHighlights = client.fetchHighlights() ?: _highlightsFlow.value
        val prevSummary = _matchSummaryFlow.value
        val nextNum = Regex("#(\\d+)").find(currentHighlights.roundLabel)
            ?.groupValues?.getOrNull(1)?.toIntOrNull()?.plus(1)
        val nextLabel = if (nextNum != null) "Rodada #$nextNum • Sábado" else currentHighlights.roundLabel

        val updatedHighlights = currentHighlights.copy(roundLabel = nextLabel)
        val resetDraw = SeedData.initialDrawState()
        val resetSummary = SeedData.initialMatchSummary().copy(
            roundLabel = nextLabel,
            topScorerGuest = prevSummary.topScorerGuest,
            topAssistGuest = prevSummary.topAssistGuest,
            mvpGuest = prevSummary.mvpGuest
        )

        client.upsertHighlights(updatedHighlights)
        client.upsertDrawState(resetDraw)
        client.upsertMatchSummary(resetSummary)

        _highlightsFlow.value = updatedHighlights
        _drawStateFlow.value = resetDraw
        _matchSummaryFlow.value = resetSummary
    }
}
