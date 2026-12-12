package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DuesConfig
import com.example.data.model.Player
import com.example.data.model.SessionRole
import com.example.domain.DuesEngine
import com.example.domain.PlayerDuesStatus
import com.example.ui.SabadouUiState
import com.example.ui.components.ClubCrestLogo
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.components.SportCard
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.LocalSabadouColors
import com.example.ui.theme.SabadouNavyDeep
import com.example.ui.theme.SabadouNavyPrimary
import com.example.ui.theme.SabadouPureWhite
import com.example.ui.theme.SabadouRed
import kotlinx.coroutines.delay
import java.util.Locale

private enum class DuesFilter {
    ALL,
    PENDING,
    PAID
}

@Composable
fun MensalidadesScreen(
    uiState: SabadouUiState,
    onUpdateDuesConfig: (title: String, description: String, pixKey: String, template: String) -> Unit,
    onMarkCurrentMonthPaid: (Long) -> Unit,
    onMarkAdvanceMonthsPaid: (Long, Int) -> Unit,
    onMarkFullYearPaid: (Long) -> Unit,
    onReopenPlayerDues: (Long) -> Unit,
    onUpdateDebtorBadge: (Long, String?) -> Unit,
    onUpdateWhatsapp: (Long, String?) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalSabadouColors.current
    val context = LocalContext.current
    val isDirector = uiState.session.role == SessionRole.DIRECTOR
    val currentYm = uiState.currentYearMonth
    val monthFullLabel = remember(currentYm) { DuesEngine.formatMonthFullPtBr(currentYm) }

    var selectedFilter by remember { mutableStateOf(DuesFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var showEditConfigSheet by remember { mutableStateOf(false) }
    var selectedPlayerId by remember { mutableStateOf<Long?>(null) }

    val selectedPlayer = remember(selectedPlayerId, uiState.players) {
        selectedPlayerId?.let { id -> uiState.players.firstOrNull { it.id == id } }
    }

    val evaluatedPlayers = remember(uiState.players, currentYm) {
        uiState.players
            .sortedBy { it.name.lowercase(Locale.getDefault()) }
            .map { player -> player to DuesEngine.evaluateStatus(player, currentYm) }
    }

    val paidCount = remember(evaluatedPlayers) { evaluatedPlayers.count { it.second.isPaid } }
    val pendingCount = remember(evaluatedPlayers) { evaluatedPlayers.count { !it.second.isPaid } }
    val totalCount = evaluatedPlayers.size

    val visiblePlayers = remember(evaluatedPlayers, selectedFilter, searchQuery) {
        val byFilter = when (selectedFilter) {
            DuesFilter.ALL -> evaluatedPlayers
            DuesFilter.PENDING -> evaluatedPlayers.filter { !it.second.isPaid }
            DuesFilter.PAID -> evaluatedPlayers.filter { it.second.isPaid }
        }
        val query = searchQuery.trim()
        if (query.isEmpty()) {
            byFilter
        } else {
            byFilter.filter { (player, _) ->
                player.name.contains(query, ignoreCase = true) ||
                    (player.debtorBadge?.contains(query, ignoreCase = true) == true)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.screenBg),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("mensalidades_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. HERO PIX & CLUB DUES CARD
            item {
                DuesPixHeroCard(
                    duesConfig = uiState.duesConfig,
                    customCrestPath = uiState.clubConfig.customCrestUrl,
                    monthLabel = monthFullLabel,
                    isDirector = isDirector,
                    onCopyPix = {
                        copyTextToClipboard(context, "Chave Pix Sabadou FC", uiState.duesConfig.pixKey)
                        onShowMessage("Chave Pix copiada: ${uiState.duesConfig.pixKey}")
                    },
                    onEditConfig = { showEditConfigSheet = true }
                )
            }

            // 2. SUMMARY METRICS & GROUP PENDING LIST BUTTON (DIRECTOR)
            item {
                DuesOverviewSummaryCard(
                    monthLabel = monthFullLabel,
                    paidCount = paidCount,
                    pendingCount = pendingCount,
                    totalCount = totalCount,
                    isDirector = isDirector,
                    onCopyPendingList = {
                        val listText = DuesEngine.buildPendingGroupListMessage(
                            players = uiState.players,
                            config = uiState.duesConfig,
                            currentYm = currentYm
                        )
                        copyTextToClipboard(context, "Lista de Pendentes Sabadou FC", listText)
                        onShowMessage("Lista de pendentes copiada para colar no grupo!")
                    }
                )
            }

            // 3. SECTION HEADER, SEARCH & FILTER CHIPS
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = "Controle dos Mensalistas ($totalCount)",
                        subtitle = if (isDirector) {
                            "Toque em um atleta para dar baixa, adicionar selo ou cobrar"
                        } else {
                            "Status atualizado automaticamente em $monthFullLabel"
                        }
                    )

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Buscar mensalista...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Limpar busca")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dues_search_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedFilter == DuesFilter.ALL,
                            onClick = { selectedFilter = DuesFilter.ALL },
                            label = { Text("Todos ($totalCount)") },
                            modifier = Modifier.testTag("dues_filter_all"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.accentRed,
                                selectedLabelColor = SabadouPureWhite
                            )
                        )
                        FilterChip(
                            selected = selectedFilter == DuesFilter.PENDING,
                            onClick = { selectedFilter = DuesFilter.PENDING },
                            label = { Text("Pendentes ($pendingCount)") },
                            leadingIcon = if (pendingCount > 0) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.WarningAmber,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            modifier = Modifier.testTag("dues_filter_pending"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.accentRed,
                                selectedLabelColor = SabadouPureWhite,
                                selectedLeadingIconColor = SabadouPureWhite
                            )
                        )
                        FilterChip(
                            selected = selectedFilter == DuesFilter.PAID,
                            onClick = { selectedFilter = DuesFilter.PAID },
                            label = { Text("Pagos ($paidCount)") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("dues_filter_paid"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.positiveGreen,
                                selectedLabelColor = SabadouPureWhite,
                                selectedLeadingIconColor = SabadouPureWhite
                            )
                        )
                    }
                }
            }

            // 4. PLAYER DUES ROWS
            if (visiblePlayers.isEmpty()) {
                item {
                    SportCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = colors.positiveGreen,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = when {
                                    searchQuery.isNotBlank() -> "Nenhum mensalista encontrado para \"$searchQuery\"."
                                    selectedFilter == DuesFilter.PENDING -> "Nenhum atleta pendente neste mês!"
                                    else -> "Nenhum atleta encontrado neste filtro."
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            } else {
                items(visiblePlayers, key = { it.first.id }) { (player, status) ->
                    val isMe = uiState.session.loggedInPlayerId == player.id
                    PlayerDuesCard(
                        player = player,
                        status = status,
                        isMe = isMe,
                        isDirector = isDirector,
                        onClick = {
                            if (isDirector) {
                                selectedPlayerId = player.id
                            }
                        }
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showEditConfigSheet && isDirector) {
        EditDuesConfigSheet(
            config = uiState.duesConfig,
            onDismiss = { showEditConfigSheet = false },
            onSave = { title, desc, pix, template ->
                onUpdateDuesConfig(title, desc, pix, template)
                showEditConfigSheet = false
            }
        )
    }

    if (selectedPlayer != null && isDirector) {
        val status = DuesEngine.evaluateStatus(selectedPlayer, currentYm)
        PlayerDuesActionSheet(
            player = selectedPlayer,
            status = status,
            duesConfig = uiState.duesConfig,
            currentYm = currentYm,
            onDismiss = { selectedPlayerId = null },
            onMarkCurrentMonthPaid = {
                onMarkCurrentMonthPaid(selectedPlayer.id)
                selectedPlayerId = null
            },
            onMarkAdvanceMonthsPaid = { months ->
                onMarkAdvanceMonthsPaid(selectedPlayer.id, months)
                selectedPlayerId = null
            },
            onMarkFullYearPaid = {
                onMarkFullYearPaid(selectedPlayer.id)
                selectedPlayerId = null
            },
            onReopenPending = {
                onReopenPlayerDues(selectedPlayer.id)
                selectedPlayerId = null
            },
            onSaveDebtorBadge = { badge ->
                onUpdateDebtorBadge(selectedPlayer.id, badge)
            },
            onSaveWhatsapp = { phone ->
                onUpdateWhatsapp(selectedPlayer.id, phone)
            },
            onSendWhatsapp = { phone, message ->
                if (phone.trim() != (selectedPlayer.whatsapp ?: "")) {
                    onUpdateWhatsapp(selectedPlayer.id, phone)
                }
                val launched = launchWhatsappIntent(context, phone, message)
                if (!launched) {
                    copyTextToClipboard(context, "Cobrança Sabadou FC", message)
                    onShowMessage("WhatsApp não encontrado. Mensagem copiada!")
                }
            },
            onSendEmail = { message ->
                val subject = DuesEngine.buildEmailSubject(uiState.duesConfig, currentYm)
                val launched = launchEmailIntent(
                    context = context,
                    recipient = selectedPlayer.linkedEmail,
                    subject = subject,
                    body = message
                )
                if (!launched) {
                    copyTextToClipboard(context, subject, message)
                    onShowMessage("App de e-mail não encontrado. Mensagem copiada!")
                }
            }
        )
    }
}

@Composable
private fun DuesPixHeroCard(
    duesConfig: DuesConfig,
    customCrestPath: String?,
    monthLabel: String,
    isDirector: Boolean,
    onCopyPix: () -> Unit,
    onEditConfig: () -> Unit
) {
    val colors = LocalSabadouColors.current
    var copiedRecently by remember { mutableStateOf(false) }

    LaunchedEffect(copiedRecently) {
        if (copiedRecently) {
            delay(2000L)
            copiedRecently = false
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dues_hero_card"),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.2.dp, SabadouRed.copy(alpha = 0.65f)),
        shadowElevation = 4.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Club navy gradient with crisp red geometric slash
            Canvas(modifier = Modifier.matchParentSize()) {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(SabadouNavyDeep, SabadouNavyPrimary, Color(0xFF1E3686)),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height)
                    )
                )
                drawLine(
                    color = SabadouRed.copy(alpha = 0.35f),
                    start = Offset(size.width * 0.72f, -20f),
                    end = Offset(size.width + 20f, size.height * 0.65f),
                    strokeWidth = 28.dp.toPx(),
                    cap = StrokeCap.Square
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.05f),
                    radius = 96.dp.toPx(),
                    center = Offset(size.width - 28.dp.toPx(), 24.dp.toPx())
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ClubCrestLogo(
                            customCrestPath = customCrestPath,
                            size = 40.dp
                        )
                        Surface(
                            color = SabadouRed,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = monthLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = SabadouPureWhite,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (isDirector) {
                        OutlinedButton(
                            onClick = onEditConfig,
                            modifier = Modifier.testTag("edit_dues_config_button"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            border = BorderStroke(1.dp, SabadouPureWhite.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = null,
                                tint = SabadouPureWhite,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Editar Aviso / Pix",
                                style = MaterialTheme.typography.labelSmall,
                                color = SabadouPureWhite
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = duesConfig.title,
                        fontFamily = BarlowCondensedFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        letterSpacing = 0.6.sp,
                        color = SabadouPureWhite
                    )
                    if (duesConfig.description.isNotBlank()) {
                        Text(
                            text = duesConfig.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SabadouPureWhite.copy(alpha = 0.86f)
                        )
                    }
                }

                // Pix Key container + 1-Tap Copy button
                Surface(
                    color = SabadouNavyDeep.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SabadouPureWhite.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Payments,
                                contentDescription = null,
                                tint = colors.positiveGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CHAVE PIX OFICIAL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SabadouPureWhite.copy(alpha = 0.68f)
                                )
                                Text(
                                    text = duesConfig.pixKey.ifBlank { "Chave Pix ainda não configurada" },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = SabadouPureWhite,
                                    modifier = Modifier.testTag("dues_pix_key_text")
                                )
                            }
                        }

                        Button(
                            onClick = {
                                copiedRecently = true
                                onCopyPix()
                            },
                            enabled = duesConfig.pixKey.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("copy_pix_button"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (copiedRecently) colors.positiveGreen else SabadouRed
                            )
                        ) {
                            Icon(
                                imageVector = if (copiedRecently) Icons.Filled.Check else Icons.Filled.ContentCopy,
                                contentDescription = null,
                                tint = SabadouPureWhite,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (copiedRecently) "Chave Pix Copiada!" else "Copiar Chave Pix",
                                style = MaterialTheme.typography.titleSmall,
                                color = SabadouPureWhite
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DuesOverviewSummaryCard(
    monthLabel: String,
    paidCount: Int,
    pendingCount: Int,
    totalCount: Int,
    isDirector: Boolean,
    onCopyPendingList: () -> Unit
) {
    val colors = LocalSabadouColors.current
    val progress = if (totalCount > 0) paidCount.toFloat() / totalCount.toFloat() else 0f
    val percent = (progress * 100f).toInt()

    SportCard(modifier = Modifier.testTag("dues_summary_card")) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "RESUMO • ${monthLabel.uppercase()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    Text(
                        text = "$paidCount de $totalCount atletas em dia ($percent%)",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$paidCount",
                            fontFamily = BarlowCondensedFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = colors.positiveGreen
                        )
                        Text(
                            text = "PAGOS",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$pendingCount",
                            fontFamily = BarlowCondensedFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = if (pendingCount > 0) colors.accentRed else colors.textSecondary
                        )
                        Text(
                            text = "PENDENTES",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = colors.positiveGreen,
                trackColor = colors.borderSubtle.copy(alpha = 0.45f)
            )

            if (isDirector) {
                OutlinedButton(
                    onClick = onCopyPendingList,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("copy_pending_list_button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colors.accentRed.copy(alpha = 0.7f))
                ) {
                    Icon(
                        imageVector = Icons.Filled.Groups,
                        contentDescription = null,
                        tint = colors.accentRed,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Copiar Lista de Pendentes para o Grupo",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.accentRed,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerDuesCard(
    player: Player,
    status: PlayerDuesStatus,
    isMe: Boolean,
    isDirector: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalSabadouColors.current
    val statusColor = if (status.isPaid) colors.positiveGreen else colors.accentRed
    val hasDebtorBadge = !status.isPaid && !player.debtorBadge.isNullOrBlank()

    SportCard(
        modifier = Modifier
            .testTag("dues_player_row_${player.id}")
            .then(
                if (isDirector) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            ),
        borderColor = when {
            isMe -> colors.accentRed.copy(alpha = 0.75f)
            hasDebtorBadge -> colors.drawAmber.copy(alpha = 0.7f)
            status.isPaid -> colors.positiveGreen.copy(alpha = 0.35f)
            else -> colors.borderSubtle
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (isMe) colors.highlightRowBg else Color.Transparent)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayerAvatar(
                name = player.name,
                photoPath = player.photoUrl,
                size = 46.dp,
                borderColor = statusColor
            )

            Spacer(Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = player.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (isMe) FontWeight.Bold else FontWeight.SemiBold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isMe) {
                        Surface(
                            color = colors.accentRed,
                            shape = RoundedCornerShape(5.dp)
                        ) {
                            Text(
                                text = "VOCÊ",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                color = SabadouPureWhite,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                Text(
                    text = status.detailSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (hasDebtorBadge) {
                    Surface(
                        color = colors.drawAmber.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(0.8.dp, colors.drawAmber.copy(alpha = 0.55f)),
                        modifier = Modifier.testTag("debtor_badge_${player.id}")
                    ) {
                        Text(
                            text = player.debtorBadge.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.drawAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.width(8.dp))

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    color = statusColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f)),
                    modifier = Modifier.testTag("dues_status_badge_${player.id}")
                ) {
                    Text(
                        text = status.statusBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                if (isDirector) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (status.isPaid) "Gerenciar" else "Dar baixa / Cobrar",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = colors.textSecondary
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

internal fun copyTextToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}

internal fun launchWhatsappIntent(context: Context, rawPhone: String?, message: String): Boolean {
    return runCatching {
        val url = DuesEngine.buildWhatsappUrl(rawPhone, message)
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}

internal fun launchEmailIntent(
    context: Context,
    recipient: String?,
    subject: String,
    body: String
): Boolean {
    return runCatching {
        val mailto = "mailto:${Uri.encode(recipient.orEmpty())}" +
            "?subject=${Uri.encode(subject)}" +
            "&body=${Uri.encode(body)}"
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse(mailto)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}
