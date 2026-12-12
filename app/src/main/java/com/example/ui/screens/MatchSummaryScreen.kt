package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DrawStage
import com.example.data.model.MatchTeam
import com.example.data.model.Player
import com.example.data.model.SessionRole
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

@Composable
fun MatchSummaryScreen(
    uiState: SabadouUiState,
    onNavigateToDraw: () -> Unit,
    onSaveSummaryDraft: (List<MatchTeam>, Map<Long, Int>, Map<Long, Int>, Map<String, Int>, Map<String, Int>) -> Unit,
    onFinalizeSummary: (List<MatchTeam>, Map<Long, Int>, Map<Long, Int>, Map<String, Int>, Map<String, Int>) -> Unit,
    onResetWeeklyCycle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalSabadouColors.current
    val isDirector = uiState.session.role == SessionRole.DIRECTOR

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
            if (isDirector) {
                if (uiState.drawStage == DrawStage.MATCH_DAY_PUBLISHED || uiState.matchSummary.teams.isNotEmpty()) {
                    StageFourMatchDayAndSummary(
                        uiState = uiState,
                        isDirector = true,
                        onSaveSummaryDraft = onSaveSummaryDraft,
                        onFinalizeSummary = onFinalizeSummary,
                        onResetWeeklyCycle = onResetWeeklyCycle
                    )
                } else {
                    DirectorPendingSummaryCard(onNavigateToDraw = onNavigateToDraw)
                }
            } else {
                PlayerReadOnlySummaryContent(uiState = uiState)
            }
        }
    }
}

@Composable
private fun DirectorPendingSummaryCard(
    onNavigateToDraw: () -> Unit
) {
    val colors = LocalSabadouColors.current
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
                    imageVector = Icons.Filled.Description,
                    contentDescription = null,
                    tint = colors.accentRed,
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = "SÚMULA DA RODADA",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Conclua a enquete e publique os times na aba Sorteio para liberar o lançamento de vitórias, empates, derrotas, gols e assistências.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onNavigateToDraw,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("go_to_draw_from_summary_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentRed)
                ) {
                    Icon(Icons.Filled.Shuffle, contentDescription = null, tint = SabadouPureWhite, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Ir para Sorteio", color = SabadouPureWhite)
                }
            }
        }
    }
}

@Composable
private fun PlayerReadOnlySummaryContent(
    uiState: SabadouUiState
) {
    val colors = LocalSabadouColors.current
    val summary = uiState.matchSummary

    if (!summary.finalized) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SportCard(
                modifier = Modifier.testTag("player_summary_pending_card"),
                borderColor = colors.borderSubtle
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.HourglassTop,
                        contentDescription = null,
                        tint = colors.drawAmber,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = "SÚMULA DA RODADA",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.drawAmber
                    )
                    Text(
                        text = "Súmula da rodada aguardando publicação da diretoria",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Assim que a diretoria finalizar os lançamentos da pelada, o placar dos times, gols e assistências da semana ficarão disponíveis aqui.",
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
    val guestsById = remember(uiState.allKnownGuests) { uiState.allKnownGuests.associateBy { it.id } }
    var activeSharePayload by remember { mutableStateOf<ShareContentPayload?>(null) }

    val orderedTeams = remember(summary.teams, summary.playerGoals, summary.guestGoals) {
        summary.teams.sortedWith(
            compareByDescending<MatchTeam> { it.wins * 3 + it.draws }
                .thenByDescending { it.wins }
                .thenBy { it.losses }
                .thenByDescending {
                    TeamDrawEngine.teamGoalsInRound(it, summary.playerGoals, summary.guestGoals)
                }
        )
    }

    val weeklyScorers = remember(summary.playerGoals, summary.guestGoals, playersById, guestsById, summary.teams) {
        buildList {
            summary.playerGoals.entries
                .filter { it.value > 0 }
                .forEach { (pId, goals) ->
                    val p = playersById[pId] ?: return@forEach
                    add(
                        ReadOnlyLeaderEntry(
                            key = "P:$pId",
                            name = p.name,
                            photoUrl = p.photoUrl,
                            stars = p.stars,
                            isGuest = false,
                            teamName = TeamDrawEngine.playerTeamInRound(summary, pId)?.name,
                            count = goals,
                            isMe = uiState.session.loggedInPlayerId == pId
                        )
                    )
                }
            summary.guestGoals.entries
                .filter { it.value > 0 }
                .forEach { (gId, goals) ->
                    val g = guestsById[gId]
                    val name = g?.name ?: summary.topScorerGuest?.takeIf { it.guestId == gId }?.name ?: "Convidado"
                    val stars = g?.stars ?: summary.topScorerGuest?.takeIf { it.guestId == gId }?.stars ?: 3.0f
                    add(
                        ReadOnlyLeaderEntry(
                            key = "G:$gId",
                            name = name,
                            photoUrl = null,
                            stars = stars,
                            isGuest = true,
                            teamName = TeamDrawEngine.guestTeamInRound(summary, gId)?.name,
                            count = goals,
                            isMe = false
                        )
                    )
                }
        }.sortedWith(compareByDescending<ReadOnlyLeaderEntry> { it.count }.thenBy { it.name })
    }

    val weeklyAssisters = remember(summary.playerAssists, summary.guestAssists, playersById, guestsById, summary.teams) {
        buildList {
            summary.playerAssists.entries
                .filter { it.value > 0 }
                .forEach { (pId, assists) ->
                    val p = playersById[pId] ?: return@forEach
                    add(
                        ReadOnlyLeaderEntry(
                            key = "P:$pId",
                            name = p.name,
                            photoUrl = p.photoUrl,
                            stars = p.stars,
                            isGuest = false,
                            teamName = TeamDrawEngine.playerTeamInRound(summary, pId)?.name,
                            count = assists,
                            isMe = uiState.session.loggedInPlayerId == pId
                        )
                    )
                }
            summary.guestAssists.entries
                .filter { it.value > 0 }
                .forEach { (gId, assists) ->
                    val g = guestsById[gId]
                    val name = g?.name ?: summary.topAssistGuest?.takeIf { it.guestId == gId }?.name ?: "Convidado"
                    val stars = g?.stars ?: summary.topAssistGuest?.takeIf { it.guestId == gId }?.stars ?: 3.0f
                    add(
                        ReadOnlyLeaderEntry(
                            key = "G:$gId",
                            name = name,
                            photoUrl = null,
                            stars = stars,
                            isGuest = true,
                            teamName = TeamDrawEngine.guestTeamInRound(summary, gId)?.name,
                            count = assists,
                            isMe = false
                        )
                    )
                }
        }.sortedWith(compareByDescending<ReadOnlyLeaderEntry> { it.count }.thenBy { it.name })
    }

    val totalRoundGoals = remember(summary.playerGoals, summary.guestGoals) {
        summary.playerGoals.values.sum() + summary.guestGoals.values.sum()
    }
    val totalRoundAssists = remember(summary.playerAssists, summary.guestAssists) {
        summary.playerAssists.values.sum() + summary.guestAssists.values.sum()
    }

    LazyColumn(
        modifier = Modifier.testTag("player_readonly_summary_list"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // Official Published Header
        item {
            SportCard(borderColor = colors.positiveGreen.copy(alpha = 0.7f)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                color = colors.positiveGreen.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "SÚMULA OFICIAL PUBLICADA",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.positiveGreen,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = summary.roundLabel,
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.textPrimary
                            )
                        }
                        IconButton(
                            onClick = {
                                activeSharePayload = ShareContentFactory.matchDayTeams(
                                    matchSummary = summary,
                                    teams = orderedTeams,
                                    players = uiState.players,
                                    clubConfig = uiState.clubConfig,
                                    guests = uiState.allKnownGuests
                                )
                            },
                            modifier = Modifier.testTag("share_readonly_summary_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = "Compartilhar súmula da rodada",
                                tint = colors.accentRed
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ReadOnlyStatPill(
                            label = "Times",
                            value = "${orderedTeams.size}",
                            accent = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        ReadOnlyStatPill(
                            label = "Gols na Rodada",
                            value = "$totalRoundGoals",
                            accent = colors.accentRed,
                            modifier = Modifier.weight(1f)
                        )
                        ReadOnlyStatPill(
                            label = "Assistências",
                            value = "$totalRoundAssists",
                            accent = colors.positiveGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Team Performance (V / E / D + Round Goals)
        item {
            SectionHeader(
                title = "Desempenho dos Times",
                subtitle = "Vitórias, empates, derrotas e gols na rodada"
            )
        }

        items(orderedTeams, key = { "ro_team_${it.id}" }) { team ->
            val teamGoals = TeamDrawEngine.teamGoalsInRound(team, summary.playerGoals, summary.guestGoals)
            val pct = TeamDrawEngine.teamAproveitamentoPercent(team)
            val members = team.memberKeys.mapNotNull { key ->
                when {
                    key.startsWith("P:") -> key.removePrefix("P:").toLongOrNull()?.let { id ->
                        playersById[id]?.let { p ->
                            ReadOnlyTeamMember(
                                name = p.name,
                                photoUrl = p.photoUrl,
                                isGuest = false,
                                goals = summary.playerGoals[id] ?: 0,
                                assists = summary.playerAssists[id] ?: 0
                            )
                        }
                    }
                    key.startsWith("G:") -> key.removePrefix("G:").let { gid ->
                        guestsById[gid]?.let { g ->
                            ReadOnlyTeamMember(
                                name = g.name,
                                photoUrl = null,
                                isGuest = true,
                                goals = summary.guestGoals[gid] ?: 0,
                                assists = summary.guestAssists[gid] ?: 0
                            )
                        }
                    }
                    else -> null
                }
            }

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
                        Surface(
                            color = colors.cardElevatedBg,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, colors.borderSubtle)
                        ) {
                            Text(
                                text = "$pct% aprov.",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ReadOnlyStatPill("Vitórias", "${team.wins}", colors.positiveGreen, Modifier.weight(1f))
                        ReadOnlyStatPill("Empates", "${team.draws}", colors.drawAmber, Modifier.weight(1f))
                        ReadOnlyStatPill("Derrotas", "${team.losses}", colors.accentRed, Modifier.weight(1f))
                        ReadOnlyStatPill("Gols", "$teamGoals", colors.textPrimary, Modifier.weight(1f))
                    }

                    if (members.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.5f))
                        Spacer(Modifier.height(8.dp))

                        members.forEach { member ->
                            val g = member.goals
                            val a = member.assists
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PlayerAvatar(
                                    name = member.name,
                                    photoPath = member.photoUrl,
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
                                if (g > 0 || a > 0) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        if (g > 0) {
                                            Surface(
                                                color = colors.accentRed.copy(alpha = 0.16f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = "${g}G",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.accentRed,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        if (a > 0) {
                                            Surface(
                                                color = colors.positiveGreen.copy(alpha = 0.16f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = "${a}A",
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
        }

        // Weekly Goals Scorers
        item {
            Spacer(Modifier.height(4.dp))
            SectionHeader(
                title = "Gols da Semana",
                subtitle = "Autores dos gols na rodada"
            )
        }

        if (weeklyScorers.isEmpty()) {
            item {
                SportCard {
                    Text(
                        text = "Nenhum gol registrado nesta súmula.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(weeklyScorers, key = { "ro_goal_${it.key}" }) { entry ->
                ReadOnlyLeaderRow(
                    entry = entry,
                    icon = Icons.Filled.SportsSoccer,
                    valueText = "${entry.count} ${if (entry.count == 1) "gol" else "gols"}",
                    accent = colors.accentRed
                )
            }
        }

        // Weekly Assists Providers
        item {
            Spacer(Modifier.height(4.dp))
            SectionHeader(
                title = "Assistências da Semana",
                subtitle = "Garçons da rodada"
            )
        }

        if (weeklyAssisters.isEmpty()) {
            item {
                SportCard {
                    Text(
                        text = "Nenhuma assistência registrada nesta súmula.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(weeklyAssisters, key = { "ro_assist_${it.key}" }) { entry ->
                ReadOnlyLeaderRow(
                    entry = entry,
                    icon = Icons.Filled.Handshake,
                    valueText = "${entry.count} assist.",
                    accent = colors.positiveGreen
                )
            }
        }
    }

    activeSharePayload?.let { payload ->
        SharePreviewSheet(
            payload = payload,
            onDismiss = { activeSharePayload = null }
        )
    }
}

private data class ReadOnlyTeamMember(
    val name: String,
    val photoUrl: String?,
    val isGuest: Boolean,
    val goals: Int,
    val assists: Int
)

private data class ReadOnlyLeaderEntry(
    val key: String,
    val name: String,
    val photoUrl: String?,
    val stars: Float,
    val isGuest: Boolean,
    val teamName: String?,
    val count: Int,
    val isMe: Boolean
)

@Composable
private fun ReadOnlyStatPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalSabadouColors.current
    Surface(
        modifier = modifier,
        color = colors.cardElevatedBg,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                fontFamily = BarlowCondensedFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = accent
            )
        }
    }
}

@Composable
private fun ReadOnlyLeaderRow(
    entry: ReadOnlyLeaderEntry,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    valueText: String,
    accent: Color
) {
    val colors = LocalSabadouColors.current
    SportCard(
        borderColor = when {
            entry.isMe -> colors.accentRed
            entry.isGuest -> colors.drawAmber.copy(alpha = 0.6f)
            else -> colors.borderSubtle
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayerAvatar(
                name = entry.name,
                photoPath = entry.photoUrl,
                size = 38.dp,
                borderColor = if (entry.isGuest) colors.drawAmber else colors.borderSubtle
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (entry.isMe) "${entry.name} (Você)" else entry.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (entry.isGuest) {
                        Surface(
                            color = colors.drawAmber.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "Convidado",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.drawAmber,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!entry.teamName.isNullOrBlank()) {
                        Text(
                            text = entry.teamName,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    StarRatingBadge(stars = entry.stars)
                }
            }
            Surface(
                color = accent.copy(alpha = 0.16f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = valueText,
                        fontFamily = BarlowCondensedFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = accent
                    )
                }
            }
        }
    }
}
