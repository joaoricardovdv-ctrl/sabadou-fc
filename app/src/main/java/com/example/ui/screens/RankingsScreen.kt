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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.RankingCategory
import com.example.data.model.SessionRole
import com.example.domain.TeamDrawEngine
import com.example.share.ShareContentFactory
import com.example.share.ShareContentPayload
import com.example.share.SharePreviewSheet
import com.example.ui.SabadouUiState
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.components.SportCard
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.LocalSabadouColors
import com.example.ui.theme.SabadouPureWhite

@Composable
fun RankingsScreen(
    category: RankingCategory,
    uiState: SabadouUiState,
    onAdjustStat: (Long, RankingCategory, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalSabadouColors.current
    val isDirector = uiState.session.role == SessionRole.DIRECTOR
    // Locked by default to prevent accidental edits
    var isEditUnlocked by remember(category) { mutableStateOf(false) }
    var activeSharePayload by remember { mutableStateOf<ShareContentPayload?>(null) }

    val rankedPlayers = remember(uiState.players, category) {
        TeamDrawEngine.rankingForCategory(uiState.players, category)
    }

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
            SectionHeader(
                title = "Ranking de ${category.title}",
                subtitle = "${rankedPlayers.size} atletas ordenados por desempenho",
                trailing = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = {
                                activeSharePayload = ShareContentFactory.seasonRanking(
                                    category = category,
                                    players = uiState.players,
                                    clubConfig = uiState.clubConfig
                                )
                            },
                            modifier = Modifier.testTag("share_ranking_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = "Compartilhar ranking de ${category.title}",
                                tint = colors.accentRed
                            )
                        }
                        if (isDirector) {
                            OutlinedButton(
                                onClick = { isEditUnlocked = !isEditUnlocked },
                                modifier = Modifier.testTag("toggle_edit_ranking_button"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isEditUnlocked) colors.positiveGreen else colors.accentRed
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (isEditUnlocked) {
                                        colors.positiveGreen.copy(alpha = 0.14f)
                                    } else Color.Transparent
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isEditUnlocked) Icons.Filled.LockOpen else Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = if (isEditUnlocked) colors.positiveGreen else colors.accentRed,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isEditUnlocked) "Travar Edição" else "Editar Números",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isEditUnlocked) colors.positiveGreen else colors.accentRed
                                )
                            }
                        }
                    }
                }
            )

            if (isDirector && isEditUnlocked) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = colors.positiveGreen.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colors.positiveGreen.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "Modo de ajuste histórico ativo. Use - / + e clique em \"Travar Edição\" ao finalizar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textPrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                items(rankedPlayers, key = { it.second.id }) { (position, player) ->
                    val value = TeamDrawEngine.valueForCategory(player, category)
                    val isLoggedPlayer = player.id == uiState.session.loggedInPlayerId
                    val isLeader = position == 1 && value > 0

                    SportCard(
                        containerColor = if (isLoggedPlayer) colors.highlightRowBg else colors.cardBg,
                        borderColor = when {
                            isLoggedPlayer -> colors.accentRed
                            isLeader -> colors.starGold.copy(alpha = 0.6f)
                            else -> colors.borderSubtle
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Position
                            Box(
                                modifier = Modifier
                                    .width(38.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        when (position) {
                                            1 -> colors.starGold.copy(alpha = 0.2f)
                                            2 -> colors.textSecondary.copy(alpha = 0.18f)
                                            3 -> colors.accentRed.copy(alpha = 0.16f)
                                            else -> Color.Transparent
                                        }
                                    )
                                    .padding(vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${position}º",
                                    fontFamily = BarlowCondensedFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 19.sp,
                                    color = when (position) {
                                        1 -> colors.starGold
                                        else -> colors.textPrimary
                                    }
                                )
                            }

                            Spacer(Modifier.width(10.dp))

                            PlayerAvatar(
                                name = player.name,
                                photoPath = player.photoUrl,
                                size = 40.dp,
                                fontSize = 14.sp
                            )

                            Spacer(Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = player.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isLoggedPlayer) {
                                        Spacer(Modifier.width(6.dp))
                                        Surface(
                                            color = colors.accentRed,
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = "VOCÊ",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SabadouPureWhite,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "$value ${if (value == 1) category.shortUnit else category.pluralUnit}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }

                            if (isDirector && isEditUnlocked) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilledTonalIconButton(
                                        onClick = { onAdjustStat(player.id, category, -1) },
                                        modifier = Modifier.size(36.dp),
                                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                                            containerColor = colors.cardElevatedBg,
                                            contentColor = colors.textPrimary
                                        )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Remove,
                                            contentDescription = "Diminuir",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = "$value",
                                        fontFamily = BarlowCondensedFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 24.sp,
                                        color = colors.textPrimary,
                                        modifier = Modifier.widthIn(min = 28.dp)
                                    )
                                    FilledTonalIconButton(
                                        onClick = { onAdjustStat(player.id, category, 1) },
                                        modifier = Modifier.size(36.dp),
                                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                                            containerColor = colors.accentRed,
                                            contentColor = SabadouPureWhite
                                        )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = "Aumentar",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = "$value",
                                    fontFamily = BarlowCondensedFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 28.sp,
                                    color = if (isLeader) colors.accentRed else colors.textPrimary
                                )
                            }
                        }
                    }
                }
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
