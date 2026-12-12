package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.Player
import com.example.ui.SabadouUiState
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.components.SportCard
import com.example.ui.components.StarRatingBadge
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.LocalSabadouColors
import com.example.ui.theme.SabadouPureWhite
import java.util.Locale
import kotlin.math.roundToInt

private enum class PlayerLinkFilter {
    ALL,
    PENDING,
    LINKED
}

@Composable
fun JogadoresScreen(
    uiState: SabadouUiState,
    onAddPlayer: (String, Float, Uri?) -> Unit,
    onUpdatePlayer: (Long, String, Float, Uri?, Boolean) -> Unit,
    onUpdatePlayerPhoto: (Long, Uri) -> Unit,
    onUnlinkPlayer: (Long, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalSabadouColors.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(PlayerLinkFilter.ALL) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingPlayer by remember { mutableStateOf<Player?>(null) }
    var unlinkingPlayer by remember { mutableStateOf<Player?>(null) }
    var photoTargetPlayerId by remember { mutableStateOf<Long?>(null) }

    val quickPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val targetId = photoTargetPlayerId
        photoTargetPlayerId = null
        if (uri != null && targetId != null) {
            onUpdatePlayerPhoto(targetId, uri)
        }
    }

    val pendingPlayers = remember(uiState.players) {
        uiState.players
            .filter { it.linkedEmail == null }
            .sortedBy { it.name.lowercase(Locale.getDefault()) }
    }
    val activeCount = uiState.players.size - pendingPlayers.size
    val waitingCount = pendingPlayers.size

    val filteredPlayers = remember(uiState.players, searchQuery, selectedFilter) {
        uiState.players
            .filter { player ->
                val matchesFilter = when (selectedFilter) {
                    PlayerLinkFilter.ALL -> true
                    PlayerLinkFilter.PENDING -> player.linkedEmail == null
                    PlayerLinkFilter.LINKED -> player.linkedEmail != null
                }
                val matchesQuery = searchQuery.isBlank() ||
                    player.name.contains(searchQuery, ignoreCase = true) ||
                    (player.linkedEmail?.contains(searchQuery, ignoreCase = true) == true)
                matchesFilter && matchesQuery
            }
            // Prioritize players who haven't linked their account yet at the top
            .sortedWith(
                compareBy<Player> { it.linkedEmail != null }
                    .thenBy { it.name.lowercase(Locale.getDefault()) }
            )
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
                title = "Elenco & Vagas",
                subtitle = "${uiState.players.size} mensalistas • $activeCount vinculados • $waitingCount aguardando cadastro"
            )

            Spacer(Modifier.height(10.dp))

            // Notification alert showing players who still haven't linked their account
            if (waitingCount > 0) {
                val previewNames = remember(pendingPlayers) {
                    val shown = pendingPlayers.take(4).map { it.name.split(" ").first() }
                    val remaining = pendingPlayers.size - shown.size
                    if (remaining > 0) "${shown.joinToString(", ")} e +$remaining"
                    else shown.joinToString(", ")
                }
                val headline = if (waitingCount == 1) {
                    "1 jogador ainda falta vincular o cadastro"
                } else {
                    "$waitingCount jogadores ainda faltam vincular o cadastro"
                }
                Surface(
                    color = colors.drawAmber.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.drawAmber.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pending_registration_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = "Aviso de cadastros pendentes",
                            tint = colors.drawAmber,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = headline,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Faltam: $previewNames",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        TextButton(
                            onClick = {
                                selectedFilter = if (selectedFilter == PlayerLinkFilter.PENDING) {
                                    PlayerLinkFilter.ALL
                                } else {
                                    PlayerLinkFilter.PENDING
                                }
                            },
                            modifier = Modifier.testTag("banner_toggle_pending_filter")
                        ) {
                            Text(
                                text = if (selectedFilter == PlayerLinkFilter.PENDING) "Ver todos" else "Filtrar",
                                color = colors.drawAmber,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Buscar jogador ou e-mail...") },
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
                    .testTag("search_players_input")
            )

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedFilter == PlayerLinkFilter.ALL,
                    onClick = { selectedFilter = PlayerLinkFilter.ALL },
                    label = { Text("Todos (${uiState.players.size})") },
                    modifier = Modifier.testTag("filter_players_all"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.accentRed,
                        selectedLabelColor = SabadouPureWhite
                    )
                )
                FilterChip(
                    selected = selectedFilter == PlayerLinkFilter.PENDING,
                    onClick = { selectedFilter = PlayerLinkFilter.PENDING },
                    label = { Text("Faltam vincular ($waitingCount)") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.HourglassEmpty,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("filter_players_pending"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.drawAmber,
                        selectedLabelColor = SabadouPureWhite,
                        selectedLeadingIconColor = SabadouPureWhite
                    )
                )
                FilterChip(
                    selected = selectedFilter == PlayerLinkFilter.LINKED,
                    onClick = { selectedFilter = PlayerLinkFilter.LINKED },
                    label = { Text("Vinculados ($activeCount)") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("filter_players_linked"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.positiveGreen,
                        selectedLabelColor = SabadouPureWhite,
                        selectedLeadingIconColor = SabadouPureWhite
                    )
                )
            }

            Spacer(Modifier.height(8.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 84.dp),
                modifier = Modifier.testTag("players_list")
            ) {
                if (filteredPlayers.isEmpty()) {
                    item(key = "empty_players_state") {
                        SportCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (selectedFilter == PlayerLinkFilter.PENDING && searchQuery.isBlank()) {
                                        Icons.Filled.CheckCircle
                                    } else {
                                        Icons.Filled.Search
                                    },
                                    contentDescription = null,
                                    tint = if (selectedFilter == PlayerLinkFilter.PENDING && searchQuery.isBlank()) {
                                        colors.positiveGreen
                                    } else {
                                        colors.textSecondary
                                    },
                                    modifier = Modifier.size(30.dp)
                                )
                                Text(
                                    text = if (selectedFilter == PlayerLinkFilter.PENDING && searchQuery.isBlank()) {
                                        "Todos os jogadores já vincularam o cadastro!"
                                    } else {
                                        "Nenhum jogador encontrado para este filtro."
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary
                                )
                            }
                        }
                    }
                }
                items(filteredPlayers, key = { it.id }) { player ->
                    val isActive = player.linkedEmail != null
                    SportCard(
                        borderColor = if (!isActive) colors.drawAmber.copy(alpha = 0.45f) else null
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable {
                                            photoTargetPlayerId = player.id
                                            quickPhotoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }
                                ) {
                                    PlayerAvatar(
                                        name = player.name,
                                        photoPath = player.photoUrl,
                                        size = 46.dp
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = player.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = if (isActive) Icons.Filled.CheckCircle else Icons.Filled.HourglassEmpty,
                                            contentDescription = null,
                                            tint = if (isActive) colors.positiveGreen else colors.drawAmber,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (isActive) {
                                                "Ativo • ${player.linkedEmail}"
                                            } else {
                                                "Aguardando Acesso"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isActive) colors.positiveGreen else colors.drawAmber,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                StarRatingBadge(stars = player.stars)
                            }

                            Spacer(Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${player.goals}G • ${player.assists}A • ${player.wins}V/${player.draws}E/${player.losses}D",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    IconButton(
                                        onClick = {
                                            photoTargetPlayerId = player.id
                                            quickPhotoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        modifier = Modifier.testTag("photo_player_${player.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AddAPhoto,
                                            contentDescription = "Alterar foto de ${player.name}",
                                            tint = colors.accentRed
                                        )
                                    }
                                    IconButton(
                                        onClick = { editingPlayer = player },
                                        modifier = Modifier.testTag("edit_player_${player.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Edit,
                                            contentDescription = "Editar ${player.name}",
                                            tint = colors.textSecondary
                                        )
                                    }
                                    if (isActive) {
                                        IconButton(
                                            onClick = { unlinkingPlayer = player },
                                            modifier = Modifier.testTag("unlink_player_${player.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.LinkOff,
                                                contentDescription = "Desconectar vaga de ${player.name}",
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

        ExtendedFloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = colors.accentRed,
            contentColor = SabadouPureWhite,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("add_player_fab"),
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text("Novo Jogador") }
        )
    }

    if (showAddDialog) {
        PlayerFormDialog(
            title = "Adicionar Jogador",
            initialName = "",
            initialStars = 3.5f,
            initialPhotoPath = null,
            showPhotoControls = true,
            confirmLabel = "Adicionar",
            onDismiss = { showAddDialog = false },
            onConfirm = { name, stars, pickedUri, _ ->
                onAddPlayer(name, stars, pickedUri)
                showAddDialog = false
            }
        )
    }

    editingPlayer?.let { player ->
        PlayerFormDialog(
            title = "Editar Jogador & Foto",
            initialName = player.name,
            initialStars = player.stars,
            initialPhotoPath = player.photoUrl,
            showPhotoControls = true,
            confirmLabel = "Salvar",
            onDismiss = { editingPlayer = null },
            onConfirm = { name, stars, pickedUri, clearPhoto ->
                onUpdatePlayer(player.id, name, stars, pickedUri, clearPhoto)
                editingPlayer = null
            }
        )
    }

    unlinkingPlayer?.let { player ->
        var resetStats by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { unlinkingPlayer = null },
            title = { Text("Desconectar Vaga") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Deseja desvincular ${player.linkedEmail} do perfil \"${player.name}\"? A vaga voltará para Aguardando Acesso."
                    )
                    Surface(
                        color = colors.cardElevatedBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, colors.borderSubtle)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp)
                        ) {
                            Checkbox(
                                checked = resetStats,
                                onCheckedChange = { resetStats = it }
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Zerar estatísticas desta vaga para um novo integrante",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = player.id
                        unlinkingPlayer = null
                        onUnlinkPlayer(id, resetStats)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentRed)
                ) {
                    Text("Desconectar", color = SabadouPureWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { unlinkingPlayer = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
fun PlayerFormDialog(
    title: String,
    initialName: String,
    initialStars: Float,
    initialPhotoPath: String? = null,
    showPhotoControls: Boolean = false,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String, Float, Uri?, Boolean) -> Unit
) {
    val colors = LocalSabadouColors.current
    var name by remember { mutableStateOf(initialName) }
    var stars by remember { mutableFloatStateOf(initialStars) }
    var pickedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var clearPhoto by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedPhotoUri = uri
            clearPhoto = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (showPhotoControls) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (pickedPhotoUri != null) {
                            AsyncImage(
                                model = pickedPhotoUri,
                                contentDescription = "Prévia da foto",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            PlayerAvatar(
                                name = name.ifBlank { "SF" },
                                photoPath = if (clearPhoto) null else initialPhotoPath,
                                size = 52.dp
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Filled.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (pickedPhotoUri != null) "Foto selecionada ✓"
                                else "Foto de Perfil",
                                maxLines = 1
                            )
                        }
                        if (!clearPhoto && (pickedPhotoUri != null || initialPhotoPath != null)) {
                            IconButton(
                                onClick = { pickedPhotoUri = null; clearPhoto = true },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Remover foto",
                                    tint = colors.accentRed
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome ou Apelido") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Classificação Técnica",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = colors.starGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = String.format(Locale.US, "%.1f", stars),
                                fontFamily = BarlowCondensedFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp
                            )
                        }
                    }
                    Slider(
                        value = stars,
                        onValueChange = { raw ->
                            stars = ((raw * 2f).roundToInt() / 2f).coerceIn(1.0f, 5.0f)
                        },
                        valueRange = 1.0f..5.0f,
                        steps = 7,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.accentRed,
                            activeTrackColor = colors.accentRed
                        )
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, stars, pickedPhotoUri, clearPhoto) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accentRed)
            ) {
                Text(confirmLabel, color = SabadouPureWhite)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
