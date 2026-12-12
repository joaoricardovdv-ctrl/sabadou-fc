package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.window.Dialog
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DrawStage
import com.example.data.model.GuestParticipant
import com.example.data.model.MatchTeam
import com.example.data.model.Player
import com.example.data.model.SessionRole
import com.example.domain.IncompleteTeamInfo
import com.example.domain.TeamDrawEngine
import com.example.share.ShareContentFactory
import com.example.share.ShareContentPayload
import com.example.share.SharePreviewSheet
import com.example.ui.SabadouUiState
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.components.SportCard
import com.example.ui.components.StarRatingBadge
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.LocalSabadouColors
import com.example.ui.theme.SabadouPureWhite
import java.util.Calendar
import java.util.Locale

@Composable
fun DrawAndMatchScreen(
    uiState: SabadouUiState,
    onReleasePoll: (String, String, String) -> Unit,
    onCastVote: (Long, Boolean) -> Unit,
    onAddGuest: (String, Float) -> Unit,
    onRemoveGuest: (String) -> Unit,
    onGenerateDraftTeams: () -> Unit,
    onAddGuestsAndGenerateDraftTeams: (List<Pair<String, Float>>) -> Unit,
    onBackToPoll: () -> Unit,
    onRenameTeam: (String, String) -> Unit,
    onMoveMember: (String, String?) -> Unit,
    onPublishTeams: () -> Unit,
    onSaveSummaryDraft: (List<MatchTeam>, Map<Long, Int>, Map<Long, Int>, Map<String, Int>, Map<String, Int>) -> Unit,
    onFinalizeSummary: (List<MatchTeam>, Map<Long, Int>, Map<Long, Int>, Map<String, Int>, Map<String, Int>) -> Unit,
    onResetWeeklyCycle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalSabadouColors.current
    val isDirector = uiState.session.role == SessionRole.DIRECTOR
    val stage = uiState.drawStage

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.screenBg),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            // Stage Progress Bar
            WeeklyStageStepper(currentStage = stage)
            Spacer(Modifier.height(14.dp))

            when (stage) {
                DrawStage.AWAITING_RELEASE -> StageOneAwaitingRelease(
                    isDirector = isDirector,
                    onReleasePoll = onReleasePoll
                )

                DrawStage.POLL_OPEN -> StageTwoPollOpen(
                    uiState = uiState,
                    isDirector = isDirector,
                    onCastVote = onCastVote,
                    onAddGuest = onAddGuest,
                    onRemoveGuest = onRemoveGuest,
                    onGenerateDraftTeams = onGenerateDraftTeams,
                    onAddGuestsAndGenerateDraftTeams = onAddGuestsAndGenerateDraftTeams
                )

                DrawStage.DRAFT_TEAMS -> StageThreeDraftTeams(
                    uiState = uiState,
                    isDirector = isDirector,
                    onGenerateDraftTeams = onGenerateDraftTeams,
                    onBackToPoll = onBackToPoll,
                    onRenameTeam = onRenameTeam,
                    onMoveMember = onMoveMember,
                    onPublishTeams = onPublishTeams
                )

                DrawStage.MATCH_DAY_PUBLISHED -> StageFourMatchDayAndSummary(
                    uiState = uiState,
                    isDirector = isDirector,
                    onSaveSummaryDraft = onSaveSummaryDraft,
                    onFinalizeSummary = onFinalizeSummary,
                    onResetWeeklyCycle = onResetWeeklyCycle
                )
            }
        }
    }
}

@Composable
private fun WeeklyStageStepper(currentStage: DrawStage) {
    val colors = LocalSabadouColors.current
    val labels = listOf("1. Liberação", "2. Enquete", "3. Rascunho", "4. Súmula")
    val activeIdx = currentStage.ordinal

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        labels.forEachIndexed { idx, label ->
            val isActive = idx == activeIdx
            val isDone = idx < activeIdx
            Surface(
                modifier = Modifier.weight(1f),
                color = when {
                    isActive -> colors.accentRed
                    isDone -> colors.positiveGreen.copy(alpha = 0.22f)
                    else -> colors.cardBg
                },
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(
                    1.dp,
                    when {
                        isActive -> colors.accentRed
                        isDone -> colors.positiveGreen
                        else -> colors.borderSubtle
                    }
                )
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        isActive -> SabadouPureWhite
                        isDone -> colors.positiveGreen
                        else -> colors.textSecondary
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun StageOneAwaitingRelease(
    isDirector: Boolean,
    onReleasePoll: (String, String, String) -> Unit
) {
    val colors = LocalSabadouColors.current
    var showReleaseDialog by remember { mutableStateOf(false) }
    val isThursday = remember {
        Calendar.getInstance().get(Calendar.DAY_OF_WEEK) == Calendar.THURSDAY
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SportCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.SportsSoccer,
                    contentDescription = null,
                    tint = colors.accentRed,
                    modifier = Modifier.size(48.dp)
                )
                if (!isDirector) {
                    Text(
                        text = "CONVOCAÇÃO DA SEMANA",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Aguardando a diretoria liberar a convocação da semana",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                } else {
                    Text(
                        text = "AGUARDANDO LIBERAÇÃO",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    if (isThursday) {
                        Surface(
                            color = colors.starGold.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, colors.starGold)
                        ) {
                            Text(
                                text = "HOJE É QUINTA-FEIRA • DIA IDEAL PARA LIBERAR!",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.starGold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    Text(
                        text = "Configure a pergunta da enquete semanal para abrir as confirmações dos atletas.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = { showReleaseDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("release_draw_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accentRed)
                    ) {
                        Text("LIBERAR SORTEIO", color = SabadouPureWhite)
                    }
                }
            }
        }
    }

    if (showReleaseDialog) {
        var question by remember { mutableStateOf("Sabadou às 16h — Quem vai?") }
        var yesText by remember { mutableStateOf("Sim") }
        var noText by remember { mutableStateOf("Não") }

        AlertDialog(
            onDismissRequest = { showReleaseDialog = false },
            title = { Text("Liberar Convocação") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = question,
                        onValueChange = { question = it },
                        label = { Text("Pergunta da enquete") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = yesText,
                            onValueChange = { yesText = it },
                            label = { Text("Botão positivo") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = noText,
                            onValueChange = { noText = it },
                            label = { Text("Botão negativo") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showReleaseDialog = false
                        onReleasePoll(question, yesText, noText)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentRed)
                ) {
                    Text("Enviar", color = SabadouPureWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showReleaseDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun StageTwoPollOpen(
    uiState: SabadouUiState,
    isDirector: Boolean,
    onCastVote: (Long, Boolean) -> Unit,
    onAddGuest: (String, Float) -> Unit,
    onRemoveGuest: (String) -> Unit,
    onGenerateDraftTeams: () -> Unit,
    onAddGuestsAndGenerateDraftTeams: (List<Pair<String, Float>>) -> Unit
) {
    val colors = LocalSabadouColors.current
    val drawState = uiState.drawState
    val votes = uiState.votes
    val guests = uiState.guests
    val confirmedPlayers = remember(uiState.players, votes) {
        uiState.players.filter { votes[it.id] == true }
    }
    val declinedPlayers = remember(uiState.players, votes) {
        uiState.players.filter { votes[it.id] == false }
    }
    val pendingPlayers = remember(uiState.players, votes) {
        uiState.players.filter { !votes.containsKey(it.id) }
    }

    val totalConfirmed = confirmedPlayers.size + guests.size
    val completion = remember(totalConfirmed) {
        TeamDrawEngine.analyzeTeamCompletion(totalConfirmed)
    }

    var showGuestDialog by remember { mutableStateOf(false) }
    var showIncompleteTeamDialog by remember { mutableStateOf(false) }
    var showMultiGuestForm by remember { mutableStateOf(false) }

    if (isDirector && showMultiGuestForm && completion.missingForNextTeam > 0) {
        MultiGuestQuickFormView(
            missingCount = completion.missingForNextTeam,
            targetTeamsCount = completion.nextTeamCount,
            startingGuestNumber = guests.size + 1,
            onBack = { showMultiGuestForm = false },
            onConfirmAndDraw = { entries ->
                showMultiGuestForm = false
                onAddGuestsAndGenerateDraftTeams(entries)
            }
        )
        return
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Question & Vote Card
        item {
            SportCard(borderColor = colors.accentRed.copy(alpha = 0.6f)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "CONVOCAÇÃO ABERTA",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.accentRed
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = drawState.pollQuestion,
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "$totalConfirmed confirmados (${completion.completeTeams} times de 5${if (completion.remainder > 0) " + ${completion.remainder} reserva(s)" else ""})",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )

                    val loggedPlayerId = uiState.session.loggedInPlayerId
                    if (!isDirector && loggedPlayerId != null) {
                        val myVote = votes[loggedPlayerId]
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onCastVote(loggedPlayerId, true) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("vote_yes_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (myVote == true) colors.positiveGreen else colors.cardElevatedBg,
                                    contentColor = if (myVote == true) SabadouPureWhite else colors.textPrimary
                                )
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(drawState.yesButtonText)
                            }
                            Button(
                                onClick = { onCastVote(loggedPlayerId, false) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("vote_no_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (myVote == false) colors.accentRed else colors.cardElevatedBg,
                                    contentColor = if (myVote == false) SabadouPureWhite else colors.textPrimary
                                )
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(drawState.noButtonText)
                            }
                        }
                    }

                    if (isDirector) {
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showGuestDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("add_guest_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("+ Convidado", maxLines = 1)
                            }
                            Button(
                                onClick = {
                                    if (completion.isExactMultiple) {
                                        onGenerateDraftTeams()
                                    } else {
                                        showIncompleteTeamDialog = true
                                    }
                                },
                                enabled = totalConfirmed > 0,
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(48.dp)
                                    .testTag("run_draw_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accentRed)
                            ) {
                                Icon(Icons.Filled.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Fazer Sorteio", color = SabadouPureWhite, maxLines = 1)
                            }
                        }
                        if (totalConfirmed == 0) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Aguardando confirmações ou adição de convidados para sortear.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.drawAmber
                            )
                        } else if (!completion.isExactMultiple) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                color = colors.drawAmber.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, colors.drawAmber.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("incomplete_team_hint")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Warning,
                                        contentDescription = null,
                                        tint = colors.drawAmber,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    val missingWord = if (completion.missingForNextTeam == 1) "jogador" else "jogadores"
                                    val teamWord = if (completion.nextTeamCount == 1) "time" else "times"
                                    Text(
                                        text = "Falta(m) ${completion.missingForNextTeam} $missingWord para completar ${completion.nextTeamCount} $teamWord de 5. Ao tocar em Fazer Sorteio, você poderá adicionar convidados.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Confirmed Players List
        item {
            SectionHeader(
                title = "Confirmados (${confirmedPlayers.size + guests.size})",
                subtitle = if (guests.isNotEmpty()) "${guests.size} convidado(s) avulso(s) incluído(s)" else null
            )
        }

        if (confirmedPlayers.isEmpty() && guests.isEmpty()) {
            item {
                SportCard {
                    Text(
                        text = "Nenhum atleta confirmou presença ainda.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(confirmedPlayers, key = { "conf_${it.id}" }) { player ->
                ParticipantPollRow(
                    player = player,
                    isDirector = isDirector,
                    statusLabel = drawState.yesButtonText,
                    statusColor = colors.positiveGreen,
                    onToggleVote = { onCastVote(player.id, false) }
                )
            }
            items(guests, key = { "guest_${it.id}" }) { guest ->
                GuestPollRow(
                    guest = guest,
                    isDirector = isDirector,
                    onRemove = { onRemoveGuest(guest.id) }
                )
            }
        }

        // Director sees Declined and Pending players (and can toggle their presence for fast check-in!)
        if (isDirector) {
            if (declinedPlayers.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(4.dp))
                    SectionHeader(title = "Não vão (${declinedPlayers.size})")
                }
                items(declinedPlayers, key = { "decl_${it.id}" }) { player ->
                    ParticipantPollRow(
                        player = player,
                        isDirector = true,
                        statusLabel = drawState.noButtonText,
                        statusColor = colors.accentRed,
                        onToggleVote = { onCastVote(player.id, true) }
                    )
                }
            }

            if (pendingPlayers.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(4.dp))
                    SectionHeader(
                        title = "Aguardando Resposta (${pendingPlayers.size})",
                        subtitle = "Toque para marcar presença manualmente"
                    )
                }
                items(pendingPlayers, key = { "pend_${it.id}" }) { player ->
                    SportCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlayerAvatar(name = player.name, photoPath = player.photoUrl, size = 36.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = player.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { onCastVote(player.id, true) }) {
                                Text(drawState.yesButtonText, color = colors.positiveGreen)
                            }
                            TextButton(onClick = { onCastVote(player.id, false) }) {
                                Text(drawState.noButtonText, color = colors.accentRed)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showGuestDialog) {
        PlayerFormDialog(
            title = "Adicionar Convidado",
            initialName = "",
            initialStars = 3.0f,
            confirmLabel = "Adicionar",
            onDismiss = { showGuestDialog = false },
            onConfirm = { name, stars, _, _ ->
                onAddGuest(name, stars)
                showGuestDialog = false
            }
        )
    }

    if (showIncompleteTeamDialog) {
        IncompleteTeamPromptDialog(
            completion = completion,
            onAddMissingGuests = {
                showIncompleteTeamDialog = false
                showMultiGuestForm = true
            },
            onDrawAnyway = {
                showIncompleteTeamDialog = false
                onGenerateDraftTeams()
            },
            onDismiss = { showIncompleteTeamDialog = false }
        )
    }
}

private data class QuickGuestEntry(
    val defaultLabel: String,
    val name: String,
    val stars: Float
)

@Composable
private fun IncompleteTeamPromptDialog(
    completion: IncompleteTeamInfo,
    onAddMissingGuests: () -> Unit,
    onDrawAnyway: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalSabadouColors.current
    val missing = completion.missingForNextTeam
    val nextTeams = completion.nextTeamCount
    val missingWord = if (missing == 1) "jogador" else "jogadores"
    val verbWord = if (missing == 1) "está faltando" else "estão faltando"
    val teamWord = if (nextTeams == 1) "time" else "times"
    val guestLabel = if (missing == 1) "Adicionar 1 convidado" else "Adicionar $missing convidados"

    Dialog(onDismissRequest = onDismiss) {
        SportCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("incomplete_team_dialog"),
            borderColor = colors.drawAmber.copy(alpha = 0.7f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = null,
                        tint = colors.drawAmber,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "TIMES INCOMPLETOS",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary
                    )
                }

                val message = if (completion.canDrawWithoutGuests) {
                    val fullTeamWord = if (completion.completeTeams == 1) "time" else "times"
                    val sobraWord = if (completion.remainder == 1) "sobra" else "sobram"
                    "Olha, $verbWord $missing $missingWord para completar $nextTeams $teamWord de 5 (${completion.totalConfirmed} confirmados: ${completion.completeTeams} $fullTeamWord completo(s) e ${completion.remainder} que $sobraWord).\n\nQuer sortear assim mesmo ou já adicionar os convidados agora?"
                } else {
                    "Olha, $verbWord $missing $missingWord para completar o 1º time de 5 (${completion.totalConfirmed} confirmado(s) até agora).\n\nDeseja adicionar os convidados agora e já fazer o sorteio?"
                }
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )

                Button(
                    onClick = onAddMissingGuests,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("dialog_add_missing_guests_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentRed)
                ) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(guestLabel, color = SabadouPureWhite)
                }

                if (completion.canDrawWithoutGuests) {
                    val sobraLabel = if (completion.remainder == 1) "1 sobra" else "${completion.remainder} sobram"
                    OutlinedButton(
                        onClick = onDrawAnyway,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dialog_draw_anyway_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Filled.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sortear assim mesmo ($sobraLabel)")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("dialog_incomplete_cancel_button")
                    ) {
                        Text("Cancelar")
                    }
                }
            }
        }
    }
}

@Composable
private fun MultiGuestQuickFormView(
    missingCount: Int,
    targetTeamsCount: Int,
    startingGuestNumber: Int,
    onBack: () -> Unit,
    onConfirmAndDraw: (List<Pair<String, Float>>) -> Unit
) {
    val colors = LocalSabadouColors.current
    val entries = remember(missingCount, startingGuestNumber) {
        mutableStateListOf<QuickGuestEntry>().apply {
            repeat(missingCount) { idx ->
                val label = "Convidado ${startingGuestNumber + idx}"
                add(QuickGuestEntry(defaultLabel = label, name = label, stars = 3.0f))
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("multi_guest_dialog"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SportCard(borderColor = colors.drawAmber.copy(alpha = 0.7f)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("multi_guest_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Voltar para enquete",
                        tint = colors.textPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "COMPLETAR $targetTeamsCount ${if (targetTeamsCount == 1) "TIME" else "TIMES"} DE 5",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Personalize nome e nível de cada convidado. Convidados entram no sorteio e concorrem aos destaques da semana, sem entrar nos rankings gerais.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            items(entries.size, key = { it }) { idx ->
                val entry = entries[idx]
                SportCard(borderColor = colors.borderSubtle) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = entry.defaultLabel.uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.drawAmber
                            )
                            StarRatingBadge(stars = entry.stars)
                        }
                        OutlinedTextField(
                            value = entry.name,
                            onValueChange = { updated ->
                                entries[idx] = entry.copy(name = updated)
                            },
                            label = { Text("Nome do convidado") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quick_guest_name_$idx")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Nível técnico (1.0★ a 5.0★)",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalIconButton(
                                    onClick = {
                                        val next = (entry.stars - 0.5f).coerceAtLeast(1.0f)
                                        entries[idx] = entry.copy(stars = next)
                                    },
                                    modifier = Modifier
                                        .size(34.dp)
                                        .testTag("quick_guest_star_dec_$idx")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Remove,
                                        contentDescription = "Diminuir nível",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                FilledTonalIconButton(
                                    onClick = {
                                        val next = (entry.stars + 0.5f).coerceAtMost(5.0f)
                                        entries[idx] = entry.copy(stars = next)
                                    },
                                    modifier = Modifier
                                        .size(34.dp)
                                        .testTag("quick_guest_star_inc_$idx")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "Aumentar nível",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(1.0f, 2.0f, 3.0f, 4.0f, 5.0f).forEach { preset ->
                                val isSelected = kotlin.math.abs(entry.stars - preset) < 0.01f
                                Surface(
                                    onClick = { entries[idx] = entry.copy(stars = preset) },
                                    color = if (isSelected) colors.starGold else colors.cardElevatedBg,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) colors.starGold else colors.borderSubtle
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("quick_guest_preset_${idx}_${preset.toInt()}")
                                ) {
                                    Text(
                                        text = "${preset.toInt()}★",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color(0xFF0A1026) else colors.textPrimary,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier
                    .weight(0.8f)
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Voltar")
            }
            Button(
                onClick = {
                    val result = entries.map { item ->
                        val cleanName = item.name.trim().ifBlank { item.defaultLabel }
                        cleanName to item.stars
                    }
                    onConfirmAndDraw(result)
                },
                modifier = Modifier
                    .weight(1.5f)
                    .height(50.dp)
                    .testTag("confirm_guests_and_draw_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accentRed)
            ) {
                Icon(Icons.Filled.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Adicionar e Sortear", color = SabadouPureWhite, maxLines = 1)
            }
        }
    }
}

@Composable
private fun ParticipantPollRow(
    player: Player,
    isDirector: Boolean,
    statusLabel: String,
    statusColor: Color,
    onToggleVote: () -> Unit
) {
    val colors = LocalSabadouColors.current
    SportCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayerAvatar(name = player.name, photoPath = player.photoUrl, size = 38.dp)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = player.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary
                )
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor
                )
            }
            StarRatingBadge(stars = player.stars)
            if (isDirector) {
                Spacer(Modifier.width(6.dp))
                IconButton(onClick = onToggleVote, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Filled.SwapHoriz,
                        contentDescription = "Alternar resposta",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GuestPollRow(
    guest: GuestParticipant,
    isDirector: Boolean,
    onRemove: () -> Unit
) {
    val colors = LocalSabadouColors.current
    SportCard(borderColor = colors.drawAmber.copy(alpha = 0.55f)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayerAvatar(name = guest.name, photoPath = null, size = 38.dp, borderColor = colors.drawAmber)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = guest.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary
                )
                Text(
                    text = "Convidado avulso",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.drawAmber
                )
            }
            StarRatingBadge(stars = guest.stars)
            if (isDirector) {
                Spacer(Modifier.width(4.dp))
                IconButton(onClick = onRemove, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Remover convidado",
                        tint = colors.accentRed,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StageThreeDraftTeams(
    uiState: SabadouUiState,
    isDirector: Boolean,
    onGenerateDraftTeams: () -> Unit,
    onBackToPoll: () -> Unit,
    onRenameTeam: (String, String) -> Unit,
    onMoveMember: (String, String?) -> Unit,
    onPublishTeams: () -> Unit
) {
    val colors = LocalSabadouColors.current

    if (!isDirector) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SportCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Groups,
                        contentDescription = null,
                        tint = colors.accentRed,
                        modifier = Modifier.size(46.dp)
                    )
                    Text(
                        text = "TIMES EM PREPARAÇÃO",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "A diretoria está ajustando o sorteio dos times em rascunho. Assim que forem lançados, aparecerão aqui.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        return
    }

    val playersById = remember(uiState.players) { uiState.players.associateBy { it.id } }
    val guestsById = remember(uiState.guests) { uiState.guests.associateBy { it.id } }
    val teams = uiState.teams
    val reserves = uiState.reserves

    var renamingTeam by remember { mutableStateOf<MatchTeam?>(null) }
    var movingMemberKey by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            val maxSpread = remember(teams, playersById, guestsById) {
                TeamDrawEngine.maxTeamAverageSpread(teams, playersById, guestsById)
            }
            SportCard(borderColor = colors.drawAmber.copy(alpha = 0.65f)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "MODO RASCUNHO PRIVADO",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.drawAmber
                        )
                        if (teams.size >= 2) {
                            val balanced = maxSpread <= 0.35
                            Surface(
                                color = (if (balanced) colors.positiveGreen else colors.drawAmber).copy(alpha = 0.16f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "Dif. máx. ${String.format(Locale.US, "%.2f", maxSpread)}★",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (balanced) colors.positiveGreen else colors.drawAmber,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                        .testTag("draft_balance_badge")
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Os jogadores ainda não veem os times. Personalize nomes, mova atletas e clique em \"Lançar Times\" quando estiver pronto.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onBackToPoll,
                            modifier = Modifier.weight(0.9f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Enquete", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onGenerateDraftTeams,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("reroll_draw_button"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Refazer", maxLines = 1)
                        }
                        Button(
                            onClick = onPublishTeams,
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("publish_teams_button"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accentRed)
                        ) {
                            Text("Lançar Times", color = SabadouPureWhite, maxLines = 1)
                        }
                    }
                }
            }
        }

        items(teams, key = { it.id }) { team ->
            val resolvedMembers = team.memberKeys.mapNotNull { resolveMember(it, playersById, guestsById) }
            val avgStars = if (resolvedMembers.isEmpty()) 0.0
            else resolvedMembers.sumOf { it.stars.toDouble() } / resolvedMembers.size

            SportCard {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = team.name.uppercase(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.textPrimary
                            )
                            IconButton(
                                onClick = { renamingTeam = team },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Renomear ${team.name}",
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${resolvedMembers.size}/5",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (resolvedMembers.size == 5) colors.positiveGreen else colors.drawAmber
                            )
                            StarRatingBadge(stars = avgStars.toFloat())
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.6f))
                    Spacer(Modifier.height(6.dp))

                    resolvedMembers.forEach { member ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlayerAvatar(
                                name = member.name,
                                photoPath = member.photoPath,
                                size = 34.dp,
                                fontSize = 12.sp
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = member.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (member.isGuest) {
                                    Text(
                                        text = "Convidado",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.drawAmber
                                    )
                                }
                            }
                            StarRatingBadge(stars = member.stars)
                            Spacer(Modifier.width(4.dp))
                            IconButton(
                                onClick = { movingMemberKey = member.key },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SwapHoriz,
                                    contentDescription = "Mover ${member.name}",
                                    tint = colors.accentRed,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (reserves.isNotEmpty()) {
            item {
                SportCard(borderColor = colors.drawAmber) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "EXCEDENTES / RESERVAS (${reserves.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.drawAmber
                        )
                        Text(
                            text = "Jogadores fora dos múltiplos de 5. Toque no ícone de troca para alocar em um time.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        Spacer(Modifier.height(8.dp))
                        reserves.forEach { key ->
                            val member = resolveMember(key, playersById, guestsById)
                            if (member != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PlayerAvatar(name = member.name, photoPath = member.photoPath, size = 32.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = member.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StarRatingBadge(stars = member.stars)
                                    IconButton(onClick = { movingMemberKey = member.key }) {
                                        Icon(
                                            imageVector = Icons.Filled.SwapHoriz,
                                            contentDescription = "Alocar ${member.name}",
                                            tint = colors.accentRed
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

    renamingTeam?.let { team ->
        var newName by remember { mutableStateOf(team.name) }
        AlertDialog(
            onDismissRequest = { renamingTeam = null },
            title = { Text("Renomear Time") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Nome do Time") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = team.id
                        renamingTeam = null
                        onRenameTeam(id, newName)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentRed)
                ) {
                    Text("Salvar", color = SabadouPureWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingTeam = null }) { Text("Cancelar") }
            }
        )
    }

    movingMemberKey?.let { key ->
        val member = resolveMember(key, playersById, guestsById)
        AlertDialog(
            onDismissRequest = { movingMemberKey = null },
            title = { Text("Mover ${member?.name ?: "Atleta"}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    teams.forEach { targetTeam ->
                        OutlinedButton(
                            onClick = {
                                movingMemberKey = null
                                onMoveMember(key, targetTeam.id)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("${targetTeam.name} (${targetTeam.memberKeys.size} atletas)")
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            movingMemberKey = null
                            onMoveMember(key, null)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Mover para Reservas")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { movingMemberKey = null }) { Text("Fechar") }
            }
        )
    }
}

@Composable
internal fun StageFourMatchDayAndSummary(
    uiState: SabadouUiState,
    isDirector: Boolean,
    onSaveSummaryDraft: (List<MatchTeam>, Map<Long, Int>, Map<Long, Int>, Map<String, Int>, Map<String, Int>) -> Unit,
    onFinalizeSummary: (List<MatchTeam>, Map<Long, Int>, Map<Long, Int>, Map<String, Int>, Map<String, Int>) -> Unit,
    onResetWeeklyCycle: () -> Unit
) {
    val colors = LocalSabadouColors.current
    val playersById = remember(uiState.players) { uiState.players.associateBy { it.id } }
    val guestsById = remember(uiState.allKnownGuests) { uiState.allKnownGuests.associateBy { it.id } }
    val summaryFinalized = uiState.matchSummary.finalized

    // Safety lock: OFF by default so scores cannot be changed by accident!
    var isSummaryEditUnlocked by remember { mutableStateOf(false) }

    // Local draft buffers while editing, synced from Supabase when locked
    var draftTeams by remember(uiState.teams, isSummaryEditUnlocked) {
        mutableStateOf(uiState.teams)
    }
    val draftGoals = remember(uiState.roundGoals, isSummaryEditUnlocked) {
        mutableStateMapOf<Long, Int>().apply { putAll(uiState.roundGoals) }
    }
    val draftAssists = remember(uiState.roundAssists, isSummaryEditUnlocked) {
        mutableStateMapOf<Long, Int>().apply { putAll(uiState.roundAssists) }
    }
    val draftGuestGoals = remember(uiState.roundGuestGoals, isSummaryEditUnlocked) {
        mutableStateMapOf<String, Int>().apply { putAll(uiState.roundGuestGoals) }
    }
    val draftGuestAssists = remember(uiState.roundGuestAssists, isSummaryEditUnlocked) {
        mutableStateMapOf<String, Int>().apply { putAll(uiState.roundGuestAssists) }
    }

    var showFinalizeDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var activeSharePayload by remember { mutableStateOf<ShareContentPayload?>(null) }

    // Regular players fielded in one of the teams
    val fieldedRegularPlayers = remember(draftTeams, playersById) {
        draftTeams.flatMap { it.memberKeys }
            .filter { it.startsWith("P:") }
            .mapNotNull { it.removePrefix("P:").toLongOrNull()?.let { id -> playersById[id] } }
            .distinctBy { it.id }
    }

    // Guests fielded in one of the teams (eligible for weekly highlights only — excluded from general rankings)
    val fieldedGuests = remember(draftTeams, guestsById) {
        draftTeams.flatMap { it.memberKeys }
            .filter { it.startsWith("G:") }
            .mapNotNull { guestsById[it.removePrefix("G:")] }
            .distinctBy { it.id }
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        if (isDirector) {
            item {
                SportCard(
                    borderColor = when {
                        summaryFinalized -> colors.positiveGreen
                        isSummaryEditUnlocked -> colors.drawAmber
                        else -> colors.borderSubtle
                    }
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (summaryFinalized) "SÚMULA PUBLICADA" else "SÚMULA DA RODADA",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = when {
                                        summaryFinalized -> "Números já consolidados nos rankings e Home."
                                        isSummaryEditUnlocked -> "Edição destravada. Salve para travar contra toques acidentais."
                                        else -> "Tela travada para evitar toques acidentais durante os jogos."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                            Icon(
                                imageVector = if (isSummaryEditUnlocked) Icons.Filled.LockOpen else Icons.Filled.Lock,
                                contentDescription = null,
                                tint = if (isSummaryEditUnlocked) colors.drawAmber else colors.positiveGreen
                            )
                        }

                        if (!summaryFinalized) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (!isSummaryEditUnlocked) {
                                    OutlinedButton(
                                        onClick = { isSummaryEditUnlocked = true },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("unlock_summary_button"),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, colors.accentRed)
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = null, tint = colors.accentRed, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Editar Súmula", color = colors.accentRed)
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            onSaveSummaryDraft(
                                                draftTeams,
                                                draftGoals.toMap(),
                                                draftAssists.toMap(),
                                                draftGuestGoals.toMap(),
                                                draftGuestAssists.toMap()
                                            )
                                            isSummaryEditUnlocked = false
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("save_summary_button"),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = colors.positiveGreen)
                                    ) {
                                        Icon(Icons.Filled.Save, contentDescription = null, tint = SabadouPureWhite, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Salvar Alterações", color = SabadouPureWhite)
                                    }
                                }
                            }

                            Button(
                                onClick = { showFinalizeDialog = true },
                                enabled = !isSummaryEditUnlocked,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("finalize_summary_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accentRed)
                            ) {
                                Icon(Icons.Filled.Publish, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (isSummaryEditUnlocked) {
                                        "Salve as alterações antes de publicar"
                                    } else {
                                        "Finalizar e Publicar Súmula"
                                    },
                                    color = SabadouPureWhite
                                )
                            }
                        } else {
                            Button(
                                onClick = { showResetDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("reset_week_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accentRed)
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Encerrar Semana e Resetar Ciclo", color = SabadouPureWhite)
                            }
                        }
                    }
                }
            }
        }

        // 1. RESULTADOS POR TIME
        item {
            SectionHeader(
                title = "Times da Rodada",
                subtitle = if (isDirector) "Vitórias, Empates e Derrotas por equipe" else "Escalações oficiais publicadas",
                trailing = {
                    IconButton(
                        onClick = {
                            activeSharePayload = ShareContentFactory.matchDayTeams(
                                matchSummary = uiState.matchSummary,
                                teams = draftTeams,
                                players = uiState.players,
                                clubConfig = uiState.clubConfig,
                                guests = uiState.allKnownGuests
                            )
                        },
                        modifier = Modifier.testTag("share_matchday_teams_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Compartilhar times e placares da rodada",
                            tint = colors.accentRed
                        )
                    }
                }
            )
        }

        items(draftTeams, key = { it.id }) { team ->
            val members = team.memberKeys.mapNotNull { resolveMember(it, playersById, guestsById) }
            val avgStars = if (members.isEmpty()) 0.0
            else members.sumOf { it.stars.toDouble() } / members.size

            SportCard {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = team.name.uppercase(),
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.textPrimary
                        )
                        StarRatingBadge(stars = avgStars.toFloat())
                    }

                    Spacer(Modifier.height(8.dp))

                    // Team W/D/L Counters
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TeamCounterBox(
                            label = "Vitórias",
                            value = team.wins,
                            accent = colors.positiveGreen,
                            editable = isDirector && isSummaryEditUnlocked && !summaryFinalized,
                            onDecrement = {
                                draftTeams = draftTeams.map {
                                    if (it.id == team.id) it.copy(wins = (it.wins - 1).coerceAtLeast(0)) else it
                                }
                            },
                            onIncrement = {
                                draftTeams = draftTeams.map {
                                    if (it.id == team.id) it.copy(wins = it.wins + 1) else it
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        TeamCounterBox(
                            label = "Empates",
                            value = team.draws,
                            accent = colors.drawAmber,
                            editable = isDirector && isSummaryEditUnlocked && !summaryFinalized,
                            onDecrement = {
                                draftTeams = draftTeams.map {
                                    if (it.id == team.id) it.copy(draws = (it.draws - 1).coerceAtLeast(0)) else it
                                }
                            },
                            onIncrement = {
                                draftTeams = draftTeams.map {
                                    if (it.id == team.id) it.copy(draws = it.draws + 1) else it
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        TeamCounterBox(
                            label = "Derrotas",
                            value = team.losses,
                            accent = colors.accentRed,
                            editable = isDirector && isSummaryEditUnlocked && !summaryFinalized,
                            onDecrement = {
                                draftTeams = draftTeams.map {
                                    if (it.id == team.id) it.copy(losses = (it.losses - 1).coerceAtLeast(0)) else it
                                }
                            },
                            onIncrement = {
                                draftTeams = draftTeams.map {
                                    if (it.id == team.id) it.copy(losses = it.losses + 1) else it
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.6f))
                    Spacer(Modifier.height(8.dp))

                    members.forEach { member ->
                        val pId = if (!member.isGuest) member.key.removePrefix("P:").toLongOrNull() else null
                        val gId = if (member.isGuest) member.key.removePrefix("G:") else null
                        val memberGoals = pId?.let { draftGoals[it] ?: 0 }
                            ?: gId?.let { draftGuestGoals[it] ?: 0 }
                            ?: 0
                        val memberAssists = pId?.let { draftAssists[it] ?: 0 }
                            ?: gId?.let { draftGuestAssists[it] ?: 0 }
                            ?: 0

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlayerAvatar(
                                name = member.name,
                                photoPath = member.photoPath,
                                size = 28.dp,
                                fontSize = 11.sp,
                                borderColor = if (member.isGuest) colors.drawAmber else colors.borderSubtle
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = member.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (member.isGuest) {
                                    Text(
                                        text = "Convidado",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.drawAmber
                                    )
                                }
                            }
                            if (memberGoals > 0 || memberAssists > 0) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (memberGoals > 0) {
                                        Surface(
                                            color = colors.accentRed.copy(alpha = 0.16f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = "${memberGoals}G",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.accentRed,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (memberAssists > 0) {
                                        Surface(
                                            color = colors.positiveGreen.copy(alpha = 0.16f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = "${memberAssists}A",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.positiveGreen,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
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

        // 2. DESEMPENHO INDIVIDUAL (Diretoria sempre vê para lançar; Jogadores veem após Súmula publicada)
        if ((fieldedRegularPlayers.isNotEmpty() || fieldedGuests.isNotEmpty()) && (isDirector || summaryFinalized)) {
            val orderedSummaryPlayers = if (!isDirector || !isSummaryEditUnlocked) {
                fieldedRegularPlayers.sortedWith(
                    compareByDescending<Player> { draftGoals[it.id] ?: 0 }
                        .thenByDescending { draftAssists[it.id] ?: 0 }
                        .thenBy { it.name }
                )
            } else {
                fieldedRegularPlayers
            }
            val orderedSummaryGuests = if (!isDirector || !isSummaryEditUnlocked) {
                fieldedGuests.sortedWith(
                    compareByDescending<GuestParticipant> { draftGuestGoals[it.id] ?: 0 }
                        .thenByDescending { draftGuestAssists[it.id] ?: 0 }
                        .thenBy { it.name }
                )
            } else {
                fieldedGuests
            }

            item {
                Spacer(Modifier.height(4.dp))
                SectionHeader(
                    title = "Desempenho Individual",
                    subtitle = if (fieldedGuests.isNotEmpty()) {
                        "Convidados concorrem aos destaques da semana, sem entrar nos rankings gerais"
                    } else {
                        "Gols e assistências dos atletas na rodada"
                    }
                )
            }

            items(orderedSummaryPlayers, key = { "sum_p_${it.id}" }) { player ->
                val goals = draftGoals[player.id] ?: 0
                val assists = draftAssists[player.id] ?: 0
                val editable = isDirector && isSummaryEditUnlocked && !summaryFinalized

                SportCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlayerAvatar(name = player.name, photoPath = player.photoUrl, size = 36.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = player.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        MiniStatStepper(
                            label = "G",
                            value = goals,
                            editable = editable,
                            onDec = { draftGoals[player.id] = (goals - 1).coerceAtLeast(0) },
                            onInc = { draftGoals[player.id] = goals + 1 }
                        )
                        Spacer(Modifier.width(8.dp))
                        MiniStatStepper(
                            label = "A",
                            value = assists,
                            editable = editable,
                            onDec = { draftAssists[player.id] = (assists - 1).coerceAtLeast(0) },
                            onInc = { draftAssists[player.id] = assists + 1 }
                        )
                    }
                }
            }

            items(orderedSummaryGuests, key = { "sum_g_${it.id}" }) { guest ->
                val goals = draftGuestGoals[guest.id] ?: 0
                val assists = draftGuestAssists[guest.id] ?: 0
                val editable = isDirector && isSummaryEditUnlocked && !summaryFinalized

                SportCard(
                    modifier = Modifier.testTag("summary_guest_row_${guest.id}"),
                    borderColor = colors.drawAmber.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlayerAvatar(
                            name = guest.name,
                            photoPath = null,
                            size = 36.dp,
                            borderColor = colors.drawAmber
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = guest.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Convidado • só destaques da semana",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.drawAmber,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        MiniStatStepper(
                            label = "G",
                            value = goals,
                            editable = editable,
                            onDec = { draftGuestGoals[guest.id] = (goals - 1).coerceAtLeast(0) },
                            onInc = { draftGuestGoals[guest.id] = goals + 1 },
                            incTag = "guest_goal_inc_${guest.id}"
                        )
                        Spacer(Modifier.width(8.dp))
                        MiniStatStepper(
                            label = "A",
                            value = assists,
                            editable = editable,
                            onDec = { draftGuestAssists[guest.id] = (assists - 1).coerceAtLeast(0) },
                            onInc = { draftGuestAssists[guest.id] = assists + 1 },
                            incTag = "guest_assist_inc_${guest.id}"
                        )
                    }
                }
            }
        }
    }

    if (showFinalizeDialog) {
        AlertDialog(
            onDismissRequest = { showFinalizeDialog = false },
            title = { Text("Publicar Súmula?") },
            text = {
                Text(
                    "Ao finalizar, vitórias/empates/derrotas, gols e assistências dos atletas fixos entram nos rankings gerais e os destaques da semana (incluindo convidados) serão atualizados na Home. Os dados de convidados nunca entram nos rankings gerais."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showFinalizeDialog = false
                        onFinalizeSummary(
                            draftTeams,
                            draftGoals.toMap(),
                            draftAssists.toMap(),
                            draftGuestGoals.toMap(),
                            draftGuestAssists.toMap()
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentRed)
                ) {
                    Text("Publicar", color = SabadouPureWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showFinalizeDialog = false }) { Text("Cancelar") }
            }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Encerrar Semana?") },
            text = {
                Text("Isso limpa a convocação e a súmula atual para iniciar o ciclo da próxima pelada. Os rankings gerais permanecem salvos.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        onResetWeeklyCycle()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentRed)
                ) {
                    Text("Encerrar", color = SabadouPureWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancelar") }
            }
        )
    }

    activeSharePayload?.let { payload ->
        SharePreviewSheet(
            payload = payload,
            onDismiss = { activeSharePayload = null }
        )
    }
}

@Composable
private fun TeamCounterBox(
    label: String,
    value: Int,
    accent: Color,
    editable: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalSabadouColors.current
    Surface(
        modifier = modifier,
        color = colors.cardElevatedBg,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )
            Spacer(Modifier.height(2.dp))
            if (editable) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = onDecrement,
                        modifier = Modifier.size(28.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = colors.cardBg,
                            contentColor = colors.textPrimary
                        )
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Diminuir $label", modifier = Modifier.size(14.dp))
                    }
                    Text(
                        text = "$value",
                        fontFamily = BarlowCondensedFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = colors.textPrimary
                    )
                    FilledTonalIconButton(
                        onClick = onIncrement,
                        modifier = Modifier.size(28.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = accent,
                            contentColor = SabadouPureWhite
                        )
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Aumentar $label", modifier = Modifier.size(14.dp))
                    }
                }
            } else {
                Text(
                    text = "$value",
                    fontFamily = BarlowCondensedFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    color = accent
                )
            }
        }
    }
}

@Composable
private fun MiniStatStepper(
    label: String,
    value: Int,
    editable: Boolean,
    onDec: () -> Unit,
    onInc: () -> Unit,
    incTag: String? = null
) {
    val colors = LocalSabadouColors.current
    Surface(
        color = colors.cardElevatedBg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, colors.borderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )
            if (editable) {
                Icon(
                    imageVector = Icons.Filled.Remove,
                    contentDescription = "Diminuir $label",
                    tint = colors.textPrimary,
                    modifier = Modifier
                        .size(20.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { onDec() }
                        .padding(2.dp)
                )
            }
            Text(
                text = "$value",
                fontFamily = BarlowCondensedFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = colors.textPrimary
            )
            if (editable) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Aumentar $label",
                    tint = colors.accentRed,
                    modifier = Modifier
                        .then(if (incTag != null) Modifier.testTag(incTag) else Modifier)
                        .size(20.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { onInc() }
                        .padding(2.dp)
                )
            }
        }
    }
}

private data class ResolvedMember(
    val key: String,
    val name: String,
    val stars: Float,
    val photoPath: String?,
    val isGuest: Boolean
)

private fun resolveMember(
    key: String,
    playersById: Map<Long, Player>,
    guestsById: Map<String, GuestParticipant>
): ResolvedMember? {
    return when {
        key.startsWith("P:") -> {
            val id = key.removePrefix("P:").toLongOrNull() ?: return null
            val p = playersById[id] ?: return null
            ResolvedMember(key, p.name, p.stars, p.photoUrl, isGuest = false)
        }
        key.startsWith("G:") -> {
            val id = key.removePrefix("G:")
            val g = guestsById[id] ?: return null
            ResolvedMember(key, g.name, g.stars, null, isGuest = true)
        }
        else -> null
    }
}
