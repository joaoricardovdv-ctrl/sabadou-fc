package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.HowToVote
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.window.Dialog
import com.example.data.model.AppDestination
import com.example.data.model.ClubHighlights
import com.example.data.model.GuestParticipant
import com.example.data.model.HighlightDisplaySubject
import com.example.data.model.MatchSummary
import com.example.data.model.MatchTeam
import com.example.data.model.Player
import com.example.data.model.RankingCategory
import com.example.data.model.SessionRole
import com.example.data.model.WeeklyGuestHighlight
import com.example.domain.DuesEngine
import com.example.domain.TeamDrawEngine
import java.util.Locale
import com.example.share.ShareCategory
import com.example.share.ShareContentFactory
import com.example.share.ShareContentPayload
import com.example.share.SharePreviewSheet
import com.example.ui.HomePopupState
import com.example.ui.SabadouUiState
import com.example.ui.components.ClubCrestLogo
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.components.SportCard
import com.example.ui.components.resolveImageModel
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.LocalSabadouColors
import com.example.ui.theme.SabadouNavyDeep
import com.example.ui.theme.SabadouNavyPrimary
import com.example.ui.theme.SabadouPureWhite

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    uiState: SabadouUiState,
    onNavigate: (AppDestination) -> Unit,
    onSaveHighlights: (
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
    ) -> Unit,
    onOpenPollFromPopup: () -> Unit,
    onDismissPollPopup: (String) -> Unit,
    onOpenTeamsFromPopup: (String) -> Unit,
    onDismissTeamsPopup: (String) -> Unit,
    onOpenDuesFromPopup: (String) -> Unit = {},
    onDismissDuesPopup: (String) -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalSabadouColors.current
    val context = LocalContext.current
    val playersById = remember(uiState.players) { uiState.players.associateBy { it.id } }

    val topScorerPlayer = uiState.highlights.topScorerOfDayId?.let { playersById[it] }
    val topAssistPlayer = uiState.highlights.topAssistOfDayId?.let { playersById[it] }
    val mvpPlayer = uiState.highlights.mvpOfDayId?.let { playersById[it] }

    val topScorerSubject = remember(uiState.highlights.topScorerOfDayId, uiState.matchSummary, playersById) {
        ShareContentFactory.resolveHighlightSubject(
            playerId = uiState.highlights.topScorerOfDayId,
            guestHighlight = uiState.matchSummary.topScorerGuest,
            playersById = playersById,
            matchSummary = uiState.matchSummary
        )
    }
    val topAssistSubject = remember(uiState.highlights.topAssistOfDayId, uiState.matchSummary, playersById) {
        ShareContentFactory.resolveHighlightSubject(
            playerId = uiState.highlights.topAssistOfDayId,
            guestHighlight = uiState.matchSummary.topAssistGuest,
            playersById = playersById,
            matchSummary = uiState.matchSummary
        )
    }
    val mvpSubject = remember(uiState.highlights.mvpOfDayId, uiState.matchSummary, playersById) {
        ShareContentFactory.resolveHighlightSubject(
            playerId = uiState.highlights.mvpOfDayId,
            guestHighlight = uiState.matchSummary.mvpGuest,
            playersById = playersById,
            matchSummary = uiState.matchSummary
        )
    }
    val winningTeam = remember(uiState.matchSummary) {
        TeamDrawEngine.winningTeamOfRound(uiState.matchSummary)
    }
    val scorerWeeklyGoals = topScorerSubject?.weeklyGoals ?: 0
    val assistWeeklyCount = topAssistSubject?.weeklyAssists ?: 0
    val mvpWeeklyGoals = mvpSubject?.weeklyGoals ?: 0
    val mvpWeeklyAssists = mvpSubject?.weeklyAssists ?: 0

    var showEditHighlightsSheet by remember { mutableStateOf(false) }
    var activeSharePayload by remember { mutableStateOf<ShareContentPayload?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.screenBg),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 0. ALERTA INTELIGENTE DE MENSALIDADE (JOGADOR PENDENTE OU DIRETORIA)
            if (uiState.session.role == SessionRole.PLAYER && uiState.isLoggedInPlayerDuesPending) {
                val monthLabel = DuesEngine.formatMonthFullPtBr(uiState.currentYearMonth)
                val badge = uiState.loggedInPlayer?.debtorBadge
                item {
                    PlayerDuesAlertBanner(
                        monthLabel = monthLabel,
                        pixKey = uiState.duesConfig.pixKey,
                        debtorBadge = badge,
                        onCopyPix = {
                            copyTextToClipboard(context, "Chave Pix Sabadou FC", uiState.duesConfig.pixKey)
                            onShowMessage("Chave Pix copiada: ${uiState.duesConfig.pixKey}")
                        },
                        onOpenDues = { onNavigate(AppDestination.DUES) }
                    )
                }
            } else if (uiState.session.role == SessionRole.DIRECTOR && uiState.pendingDuesPlayers.isNotEmpty()) {
                val monthLabel = DuesEngine.formatMonthFullPtBr(uiState.currentYearMonth)
                item {
                    DirectorDuesSummaryBanner(
                        monthLabel = monthLabel,
                        pendingCount = uiState.pendingDuesPlayers.size,
                        paidCount = uiState.paidDuesPlayers.size,
                        onOpenDues = { onNavigate(AppDestination.DUES) }
                    )
                }
            }

            // 1. BLOCO SUPERIOR — DESTAQUE DA SEMANA / RODADA
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(
                        title = "Destaque da Semana",
                        subtitle = uiState.highlights.roundLabel,
                        trailing = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        activeSharePayload = ShareContentFactory.weeklyHighlightsOverview(
                                            highlights = uiState.highlights,
                                            matchSummary = uiState.matchSummary,
                                            clubConfig = uiState.clubConfig,
                                            players = uiState.players
                                        )
                                    },
                                    modifier = Modifier.testTag("share_weekly_highlights_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Share,
                                        contentDescription = "Compartilhar destaques da semana",
                                        tint = colors.accentRed
                                    )
                                }
                                if (uiState.session.role == SessionRole.DIRECTOR) {
                                    OutlinedButton(
                                        onClick = { showEditHighlightsSheet = true },
                                        modifier = Modifier.testTag("edit_highlights_button"),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        border = BorderStroke(1.dp, colors.accentRed),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Edit,
                                            contentDescription = null,
                                            tint = colors.accentRed,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Editar",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.accentRed
                                        )
                                    }
                                }
                            }
                        }
                    )

                    // Time da Semana Hero Banner
                    TeamOfTheWeekBanner(
                        photoPath = uiState.highlights.teamOfTheWeekPhotoUrl,
                        customCrestPath = uiState.clubConfig.customCrestUrl,
                        roundLabel = uiState.highlights.roundLabel,
                        winningTeam = winningTeam,
                        onShare = {
                            activeSharePayload = ShareContentFactory.teamOfTheWeek(
                                highlights = uiState.highlights,
                                matchSummary = uiState.matchSummary,
                                clubConfig = uiState.clubConfig,
                                players = uiState.players
                            )
                        }
                    )

                    // 3 Highlights side by side (supports both regular players & guests with exclusive weekly stats!)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RoundHighlightCard(
                            label = "Artilheiro do Dia",
                            icon = Icons.Filled.SportsSoccer,
                            subject = topScorerSubject,
                            statText = if (topScorerSubject != null) {
                                "$scorerWeeklyGoals ${if (scorerWeeklyGoals == 1) "gol" else "gols"}"
                            } else null,
                            highlightPhotoPath = uiState.highlights.topScorerPhotoUrl,
                            accentColor = colors.accentRed,
                            onShare = {
                                activeSharePayload = ShareContentFactory.playerHighlight(
                                    category = ShareCategory.TOP_SCORER,
                                    badge = "ARTILHEIRO DA SEMANA",
                                    player = topScorerPlayer,
                                    customHighlightPhotoUrl = uiState.highlights.topScorerPhotoUrl,
                                    highlights = uiState.highlights,
                                    matchSummary = uiState.matchSummary,
                                    clubConfig = uiState.clubConfig,
                                    guestHighlight = uiState.matchSummary.topScorerGuest
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("highlight_card_top_scorer")
                        )
                        RoundHighlightCard(
                            label = "Assistências",
                            icon = Icons.Filled.Handshake,
                            subject = topAssistSubject,
                            statText = if (topAssistSubject != null) {
                                "$assistWeeklyCount assist."
                            } else null,
                            highlightPhotoPath = uiState.highlights.topAssistPhotoUrl,
                            accentColor = colors.positiveGreen,
                            onShare = {
                                activeSharePayload = ShareContentFactory.playerHighlight(
                                    category = ShareCategory.TOP_ASSIST,
                                    badge = "ASSISTÊNCIAS DA SEMANA",
                                    player = topAssistPlayer,
                                    customHighlightPhotoUrl = uiState.highlights.topAssistPhotoUrl,
                                    highlights = uiState.highlights,
                                    matchSummary = uiState.matchSummary,
                                    clubConfig = uiState.clubConfig,
                                    guestHighlight = uiState.matchSummary.topAssistGuest
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("highlight_card_top_assist")
                        )
                        RoundHighlightCard(
                            label = "Craque do Dia",
                            icon = Icons.Filled.EmojiEvents,
                            subject = mvpSubject,
                            statText = if (mvpSubject != null) {
                                if (mvpWeeklyGoals > 0 || mvpWeeklyAssists > 0) {
                                    "${mvpWeeklyGoals}G • ${mvpWeeklyAssists}A"
                                } else {
                                    "★ ${String.format(Locale.US, "%.1f", mvpSubject.stars)}"
                                }
                            } else null,
                            highlightPhotoPath = uiState.highlights.mvpPhotoUrl,
                            accentColor = colors.starGold,
                            onShare = {
                                activeSharePayload = ShareContentFactory.playerHighlight(
                                    category = ShareCategory.MVP,
                                    badge = "CRAQUE DA SEMANA",
                                    player = mvpPlayer,
                                    customHighlightPhotoUrl = uiState.highlights.mvpPhotoUrl,
                                    highlights = uiState.highlights,
                                    matchSummary = uiState.matchSummary,
                                    clubConfig = uiState.clubConfig,
                                    guestHighlight = uiState.matchSummary.mvpGuest
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("highlight_card_mvp")
                        )
                    }
                }
            }

            // 2. BLOCO INTERMEDIÁRIO — EXCLUSIVO PARA JOGADOR LOGADO
            if (uiState.session.role == SessionRole.PLAYER && uiState.loggedInPlayer != null) {
                val me = uiState.loggedInPlayer!!
                val myPositions = TeamDrawEngine.playerAllPositions(uiState.players, me.id)

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(
                            title = "Minhas Estatísticas e Posição",
                            subtitle = me.name,
                            trailing = {
                                IconButton(
                                    onClick = {
                                        activeSharePayload = ShareContentFactory.myStats(
                                            player = me,
                                            allPlayers = uiState.players,
                                            clubConfig = uiState.clubConfig
                                        )
                                    },
                                    modifier = Modifier.testTag("share_my_stats_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Share,
                                        contentDescription = "Compartilhar minhas estatísticas",
                                        tint = colors.accentRed
                                    )
                                }
                            }
                        )
                        SportCard(
                            borderColor = colors.accentRed.copy(alpha = 0.55f)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    PlayerAvatar(
                                        name = me.name,
                                        photoPath = me.photoUrl,
                                        size = 46.dp
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = me.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = "Desempenho individual na temporada",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                }

                                Spacer(Modifier.height(12.dp))

                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    myPositions.forEach { stat ->
                                        val dest = destinationForCategory(stat.category)
                                        val unit = stat.category.shortUnit
                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { onNavigate(dest) },
                                            color = colors.cardElevatedBg,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, colors.borderSubtle)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(
                                                    horizontal = 12.dp,
                                                    vertical = 8.dp
                                                )
                                            ) {
                                                Text(
                                                    text = stat.category.title.uppercase(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.textSecondary
                                                )
                                                Spacer(Modifier.height(2.dp))
                                                Row(
                                                    verticalAlignment = Alignment.Bottom,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = "${stat.value} $unit",
                                                        fontFamily = BarlowCondensedFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 18.sp,
                                                        color = colors.textPrimary
                                                    )
                                                    Text(
                                                        text = "• ${stat.position}º lugar",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = colors.accentRed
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

            // 3. BLOCO INFERIOR — RESUMO GERAL DA TEMPORADA
            item {
                SectionHeader(
                    title = "Resumo Geral da Temporada",
                    subtitle = "Líderes atuais em cada categoria"
                )
            }

            items(RankingCategory.entries) { category ->
                val top3 = TeamDrawEngine.rankingForCategory(uiState.players, category).take(3)
                SeasonLeaderCompactCard(
                    category = category,
                    topPlayers = top3,
                    loggedInPlayerId = uiState.session.loggedInPlayerId,
                    onViewFull = { onNavigate(destinationForCategory(category)) },
                    onShare = {
                        activeSharePayload = ShareContentFactory.seasonRanking(
                            category = category,
                            players = uiState.players,
                            clubConfig = uiState.clubConfig
                        )
                    }
                )
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    // Smart Home Pop-up for Players (unvoted poll or unseen drawn teams)
    when (val popup = uiState.activeHomePopup) {
        is HomePopupState.UnvotedPoll -> {
            HomeActionPopupDialog(
                badge = "ENQUETE DA SEMANA",
                icon = Icons.Filled.HowToVote,
                title = "Enquete da semana aberta! Confirme sua presença",
                description = "${popup.question} (${popup.confirmedCount} confirmado(s) até agora). Responda agora para garantir vaga no sorteio.",
                primaryLabel = "Ir para o Sorteio",
                onPrimaryClick = onOpenPollFromPopup,
                onDismiss = { onDismissPollPopup(popup.signature) }
            )
        }
        is HomePopupState.TeamsDrawnUnseen -> {
            val teamNote = if (!popup.playerTeamName.isNullOrBlank()) {
                "Você foi escalado no ${popup.playerTeamName}! Confira sua equipe e os ${popup.teamsCount} times da rodada (${popup.roundLabel})."
            } else {
                "Confira sua equipe e as escalações dos ${popup.teamsCount} times da rodada (${popup.roundLabel})."
            }
            HomeActionPopupDialog(
                badge = "TIMES SORTEADOS",
                icon = Icons.Filled.Groups,
                title = "Os times da pelada já foram sorteados! Confira sua equipe",
                description = teamNote,
                primaryLabel = "Ver no Sorteio",
                onPrimaryClick = { onOpenTeamsFromPopup(popup.signature) },
                onDismiss = { onDismissTeamsPopup(popup.signature) }
            )
        }
        is HomePopupState.PlayerDuesPending -> {
            val badgeNote = popup.debtorBadge?.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""
            HomeActionPopupDialog(
                badge = "MENSALIDADE PENDENTE",
                icon = Icons.Filled.Payments,
                title = "Mensalidade de ${popup.monthLabel} em aberto$badgeNote",
                description = "Sua mensalidade deste mês ainda está pendente. Abra a aba Mensalidades para conferir as regras e copiar a chave Pix (${popup.pixKey}).",
                primaryLabel = "Abrir Mensalidades",
                onPrimaryClick = { onOpenDuesFromPopup(popup.signature) },
                onDismiss = { onDismissDuesPopup(popup.signature) }
            )
        }
        is HomePopupState.DirectorDuesPending -> {
            val playersWord = if (popup.pendingCount == 1) "jogador" else "jogadores"
            val paidCount = (popup.totalCount - popup.pendingCount).coerceAtLeast(0)
            HomeActionPopupDialog(
                badge = "MENSALIDADES DO MÊS",
                icon = Icons.Filled.Payments,
                title = "${popup.pendingCount} $playersWord com mensalidade pendente neste mês",
                description = "Referência ${popup.monthLabel}: $paidCount de ${popup.totalCount} pagos. Acesse Mensalidades para dar baixa ou cobrar no WhatsApp em 1 clique.",
                primaryLabel = "Ver Mensalidades",
                onPrimaryClick = { onOpenDuesFromPopup(popup.signature) },
                onDismiss = { onDismissDuesPopup(popup.signature) }
            )
        }
        HomePopupState.None -> Unit
    }

    activeSharePayload?.let { payload ->
        SharePreviewSheet(
            payload = payload,
            onDismiss = { activeSharePayload = null }
        )
    }

    if (showEditHighlightsSheet) {
        EditHighlightsSheet(
            highlights = uiState.highlights,
            matchSummary = uiState.matchSummary,
            players = uiState.players,
            guests = uiState.allKnownGuests,
            onDismiss = { showEditHighlightsSheet = false },
            onSave = { roundLabel, teamUri, clearTeam, scorerId, scorerGuest, scorerUri, clearScorer, assistId, assistGuest, assistUri, clearAssist, mvpId, mvpGuest, mvpUri, clearMvp ->
                onSaveHighlights(
                    roundLabel,
                    teamUri, clearTeam,
                    scorerId, scorerGuest, scorerUri, clearScorer,
                    assistId, assistGuest, assistUri, clearAssist,
                    mvpId, mvpGuest, mvpUri, clearMvp
                )
                showEditHighlightsSheet = false
            }
        )
    }
}

@Composable
private fun TeamOfTheWeekBanner(
    photoPath: String?,
    customCrestPath: String?,
    roundLabel: String,
    winningTeam: MatchTeam?,
    onShare: () -> Unit
) {
    val colors = LocalSabadouColors.current
    val photoModel = resolveImageModel(photoPath)

    SportCard(
        modifier = Modifier.height(196.dp),
        borderColor = colors.borderSubtle
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (photoModel != null) {
                AsyncImage(
                    model = photoModel,
                    contentDescription = "Foto do Time da Semana",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, SabadouNavyDeep.copy(alpha = 0.88f))
                            )
                        )
                )
            } else {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(SabadouNavyDeep, SabadouNavyPrimary, Color(0xFF1D3280))
                        )
                    )
                    val lineColor = Color.White.copy(alpha = 0.14f)
                    val stroke = Stroke(width = 2.dp.toPx())
                    drawRect(
                        color = lineColor,
                        topLeft = Offset(20.dp.toPx(), 16.dp.toPx()),
                        size = androidx.compose.ui.geometry.Size(
                            size.width - 40.dp.toPx(),
                            size.height - 32.dp.toPx()
                        ),
                        style = stroke
                    )
                    drawLine(
                        color = lineColor,
                        start = Offset(size.width / 2f, 16.dp.toPx()),
                        end = Offset(size.width / 2f, size.height - 16.dp.toPx()),
                        strokeWidth = 2.dp.toPx()
                    )
                    drawCircle(
                        color = lineColor,
                        radius = 34.dp.toPx(),
                        center = Offset(size.width / 2f, size.height / 2f),
                        style = stroke
                    )
                }

                ClubCrestLogo(
                    customCrestPath = customCrestPath,
                    size = 78.dp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(bottom = 22.dp)
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = colors.accentRed,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "TIME DA SEMANA",
                                style = MaterialTheme.typography.labelSmall,
                                color = SabadouPureWhite,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (winningTeam != null) {
                            Surface(
                                color = SabadouNavyDeep.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, colors.positiveGreen.copy(alpha = 0.7f))
                            ) {
                                Text(
                                    text = "${winningTeam.name} • ${winningTeam.wins}V ${winningTeam.draws}E ${winningTeam.losses}D",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SabadouPureWhite,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = roundLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = SabadouPureWhite
                    )
                }
                if (winningTeam != null) {
                    val pct = TeamDrawEngine.teamAproveitamentoPercent(winningTeam)
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "$pct%",
                            fontFamily = BarlowCondensedFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            color = colors.positiveGreen
                        )
                        Text(
                            text = "aproveit.",
                            style = MaterialTheme.typography.labelSmall,
                            color = SabadouPureWhite.copy(alpha = 0.78f)
                        )
                    }
                } else if (photoModel == null) {
                    Text(
                        text = "Sabadou FC",
                        fontFamily = BarlowCondensedFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = SabadouPureWhite.copy(alpha = 0.78f)
                    )
                }
            }

            IconButton(
                onClick = onShare,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(SabadouNavyDeep.copy(alpha = 0.72f))
                    .testTag("share_team_of_week_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = "Compartilhar Time da Semana",
                    tint = SabadouPureWhite,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun RoundHighlightCard(
    label: String,
    icon: ImageVector,
    subject: HighlightDisplaySubject?,
    statText: String?,
    highlightPhotoPath: String?,
    accentColor: Color,
    onShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalSabadouColors.current
    val customHighlightModel = resolveImageModel(highlightPhotoPath)

    SportCard(
        modifier = modifier.clickable { onShare() },
        borderColor = if (subject?.isGuest == true) colors.drawAmber.copy(alpha = 0.65f) else colors.borderSubtle
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(8.dp))
            if (customHighlightModel != null) {
                AsyncImage(
                    model = customHighlightModel,
                    contentDescription = "Foto em campo de $label",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                PlayerAvatar(
                    name = subject?.name ?: "--",
                    photoPath = subject?.photoUrl,
                    size = 56.dp,
                    borderColor = if (subject?.isGuest == true) colors.drawAmber else accentColor
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = subject?.name ?: "A definir",
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            if (subject?.isGuest == true) {
                Spacer(Modifier.height(2.dp))
                Surface(
                    color = colors.drawAmber.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(5.dp),
                    modifier = Modifier.testTag("highlight_guest_badge")
                ) {
                    Text(
                        text = "CONVIDADO",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        color = colors.drawAmber,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }
            if (!statText.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Surface(
                    color = accentColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = statText,
                        fontFamily = BarlowCondensedFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = "Compartilhar $label",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Compartilhar",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
            }
        }
    }
}

@Composable
private fun SeasonLeaderCompactCard(
    category: RankingCategory,
    topPlayers: List<Pair<Int, Player>>,
    loggedInPlayerId: Long?,
    onViewFull: () -> Unit,
    onShare: () -> Unit
) {
    val colors = LocalSabadouColors.current
    SportCard(
        modifier = Modifier
            .testTag("home_leader_${category.name.lowercase()}")
            .clickable { onViewFull() }
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${category.title} Geral".uppercase(),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Compartilhar ranking ${category.title}",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Ver ranking",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accentRed
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.accentRed,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.6f))
            Spacer(Modifier.height(8.dp))

            topPlayers.forEachIndexed { index, (position, player) ->
                val value = TeamDrawEngine.valueForCategory(player, category)
                val isMe = player.id == loggedInPlayerId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isMe) colors.highlightRowBg else Color.Transparent)
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${position}º",
                        fontFamily = BarlowCondensedFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = if (index == 0) colors.starGold else colors.textSecondary,
                        modifier = Modifier.width(26.dp)
                    )
                    PlayerAvatar(
                        name = player.name,
                        photoPath = player.photoUrl,
                        size = 30.dp,
                        fontSize = 11.sp
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = player.name,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (isMe) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "$value",
                        fontFamily = BarlowCondensedFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = if (index == 0) colors.accentRed else colors.textPrimary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditHighlightsSheet(
    highlights: ClubHighlights,
    matchSummary: MatchSummary,
    players: List<Player>,
    guests: List<GuestParticipant>,
    onDismiss: () -> Unit,
    onSave: (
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
    ) -> Unit
) {
    val colors = LocalSabadouColors.current
    var roundLabel by remember { mutableStateOf(highlights.roundLabel) }

    var pickedTeamUri by remember { mutableStateOf<Uri?>(null) }
    var clearTeamPhoto by remember { mutableStateOf(false) }

    var scorerId by remember { mutableStateOf(highlights.topScorerOfDayId) }
    var scorerGuest by remember { mutableStateOf(matchSummary.topScorerGuest) }
    var pickedScorerUri by remember { mutableStateOf<Uri?>(null) }
    var clearScorerPhoto by remember { mutableStateOf(false) }

    var assistId by remember { mutableStateOf(highlights.topAssistOfDayId) }
    var assistGuest by remember { mutableStateOf(matchSummary.topAssistGuest) }
    var pickedAssistUri by remember { mutableStateOf<Uri?>(null) }
    var clearAssistPhoto by remember { mutableStateOf(false) }

    var mvpId by remember { mutableStateOf(highlights.mvpOfDayId) }
    var mvpGuest by remember { mutableStateOf(matchSummary.mvpGuest) }
    var pickedMvpUri by remember { mutableStateOf<Uri?>(null) }
    var clearMvpPhoto by remember { mutableStateOf(false) }

    val availableGuests = remember(guests, matchSummary) {
        val extras = listOfNotNull(
            matchSummary.topScorerGuest,
            matchSummary.topAssistGuest,
            matchSummary.mvpGuest
        ).map { GuestParticipant(it.guestId, it.name, it.stars) }
        (guests + extras).distinctBy { it.id }
    }

    val teamPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) { pickedTeamUri = uri; clearTeamPhoto = false } }

    val scorerPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) { pickedScorerUri = uri; clearScorerPhoto = false } }

    val assistPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) { pickedAssistUri = uri; clearAssistPhoto = false } }

    val mvpPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) { pickedMvpUri = uri; clearMvpPhoto = false } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.cardBg,
        contentColor = colors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "EDITAR DESTAQUES DA SEMANA",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
            Text(
                text = "As fotos enviadas aqui aparecem apenas na Home e não alteram a foto de perfil dos atletas. Convidados da rodada também podem ser escolhidos como destaque.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )

            OutlinedTextField(
                value = roundLabel,
                onValueChange = { roundLabel = it },
                label = { Text("Título da Rodada") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            HighlightPhotoRow(
                title = "Foto do Time da Semana",
                hasExistingPhoto = !clearTeamPhoto && (pickedTeamUri != null || highlights.teamOfTheWeekPhotoUrl != null),
                isNewSelection = pickedTeamUri != null,
                onPick = {
                    teamPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onClear = { pickedTeamUri = null; clearTeamPhoto = true }
            )

            HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.5f))

            HighlightSubjectSelectDropdown(
                label = "Artilheiro do Dia",
                players = players,
                guests = availableGuests,
                matchSummary = matchSummary,
                selectedPlayerId = scorerId,
                selectedGuest = scorerGuest,
                onSelectPlayer = { id -> scorerId = id; scorerGuest = null },
                onSelectGuest = { g -> scorerId = null; scorerGuest = g }
            )
            HighlightPhotoRow(
                title = "Foto em campo • Artilheiro",
                hasExistingPhoto = !clearScorerPhoto && (pickedScorerUri != null || highlights.topScorerPhotoUrl != null),
                isNewSelection = pickedScorerUri != null,
                onPick = {
                    scorerPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onClear = { pickedScorerUri = null; clearScorerPhoto = true }
            )

            HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.5f))

            HighlightSubjectSelectDropdown(
                label = "Líder de Assistências do Dia",
                players = players,
                guests = availableGuests,
                matchSummary = matchSummary,
                selectedPlayerId = assistId,
                selectedGuest = assistGuest,
                onSelectPlayer = { id -> assistId = id; assistGuest = null },
                onSelectGuest = { g -> assistId = null; assistGuest = g }
            )
            HighlightPhotoRow(
                title = "Foto em campo • Assistências",
                hasExistingPhoto = !clearAssistPhoto && (pickedAssistUri != null || highlights.topAssistPhotoUrl != null),
                isNewSelection = pickedAssistUri != null,
                onPick = {
                    assistPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onClear = { pickedAssistUri = null; clearAssistPhoto = true }
            )

            HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.5f))

            HighlightSubjectSelectDropdown(
                label = "Craque / Destaque do Dia",
                players = players,
                guests = availableGuests,
                matchSummary = matchSummary,
                selectedPlayerId = mvpId,
                selectedGuest = mvpGuest,
                onSelectPlayer = { id -> mvpId = id; mvpGuest = null },
                onSelectGuest = { g -> mvpId = null; mvpGuest = g }
            )
            HighlightPhotoRow(
                title = "Foto em campo • Craque do Dia",
                hasExistingPhoto = !clearMvpPhoto && (pickedMvpUri != null || highlights.mvpPhotoUrl != null),
                isNewSelection = pickedMvpUri != null,
                onPick = {
                    mvpPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onClear = { pickedMvpUri = null; clearMvpPhoto = true }
            )

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = {
                    onSave(
                        roundLabel,
                        pickedTeamUri, clearTeamPhoto,
                        scorerId, scorerGuest, pickedScorerUri, clearScorerPhoto,
                        assistId, assistGuest, pickedAssistUri, clearAssistPhoto,
                        mvpId, mvpGuest, pickedMvpUri, clearMvpPhoto
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accentRed)
            ) {
                Text("SALVAR DESTAQUES", color = SabadouPureWhite)
            }
        }
    }
}

@Composable
private fun HighlightPhotoRow(
    title: String,
    hasExistingPhoto: Boolean,
    isNewSelection: Boolean,
    onPick: () -> Unit,
    onClear: () -> Unit
) {
    val colors = LocalSabadouColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = onPick,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(10.dp)
        ) {
            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = when {
                    isNewSelection -> "$title (Nova ✓)"
                    hasExistingPhoto -> "$title (Trocar)"
                    else -> title
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (hasExistingPhoto) {
            IconButton(onClick = onClear) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Remover $title",
                    tint = colors.accentRed
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HighlightSubjectSelectDropdown(
    label: String,
    players: List<Player>,
    guests: List<GuestParticipant>,
    matchSummary: MatchSummary,
    selectedPlayerId: Long?,
    selectedGuest: WeeklyGuestHighlight?,
    onSelectPlayer: (Long) -> Unit,
    onSelectGuest: (WeeklyGuestHighlight) -> Unit
) {
    val colors = LocalSabadouColors.current
    var expanded by remember { mutableStateOf(false) }
    val selectedName = when {
        selectedPlayerId != null -> players.firstOrNull { it.id == selectedPlayerId }?.name ?: "Selecionar atleta"
        selectedGuest != null -> "${selectedGuest.name} (Convidado)"
        else -> "Selecionar atleta ou convidado"
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = selectedName,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            if (guests.isNotEmpty()) {
                guests.forEach { guest ->
                    DropdownMenuItem(
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(guest.name)
                                Text(
                                    text = "Convidado",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.drawAmber
                                )
                            }
                        },
                        onClick = {
                            onSelectGuest(
                                WeeklyGuestHighlight(
                                    guestId = guest.id,
                                    name = guest.name,
                                    stars = guest.stars,
                                    goalsInRound = matchSummary.guestGoals[guest.id] ?: 0,
                                    assistsInRound = matchSummary.guestAssists[guest.id] ?: 0
                                )
                            )
                            expanded = false
                        }
                    )
                }
                HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.5f))
            }
            players.forEach { player ->
                DropdownMenuItem(
                    text = { Text(player.name) },
                    onClick = {
                        onSelectPlayer(player.id)
                        expanded = false
                    }
                )
            }
        }
    }
}

fun destinationForCategory(category: RankingCategory): AppDestination = when (category) {
    RankingCategory.GOALS -> AppDestination.GOALS
    RankingCategory.ASSISTS -> AppDestination.ASSISTS
    RankingCategory.WINS -> AppDestination.WINS
    RankingCategory.DRAWS -> AppDestination.DRAWS
    RankingCategory.LOSSES -> AppDestination.LOSSES
}

@Composable
private fun HomeActionPopupDialog(
    badge: String,
    icon: ImageVector,
    title: String,
    description: String,
    primaryLabel: String,
    onPrimaryClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalSabadouColors.current
    Dialog(onDismissRequest = onDismiss) {
        SportCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_smart_popup")
                .clickable { onPrimaryClick() },
            borderColor = colors.accentRed
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = colors.accentRed,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = SabadouPureWhite,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = SabadouPureWhite
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(30.dp)
                            .testTag("popup_dismiss_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Fechar aviso",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(0.75f)
                    ) {
                        Text("Depois", color = colors.textSecondary)
                    }
                    Button(
                        onClick = onPrimaryClick,
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("popup_primary_action"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accentRed)
                    ) {
                        Text(primaryLabel, color = SabadouPureWhite, maxLines = 1)
                    }
                }
            }
        }
    }
}
