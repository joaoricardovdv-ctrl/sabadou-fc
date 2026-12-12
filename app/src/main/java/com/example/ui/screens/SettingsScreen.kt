package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.net.toUri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.NotificationSettings
import com.example.data.model.SessionRole
import com.example.domain.TeamDrawEngine
import com.example.notifications.SabadouNotificationHelper
import com.example.ui.SabadouUiState
import com.example.ui.components.ClubCrestLogo
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.components.SportCard
import com.example.ui.components.StarRatingBadge
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.LocalSabadouColors
import com.example.ui.theme.SabadouNavyDeep
import com.example.ui.theme.SabadouPureWhite
import java.net.URLEncoder

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: SabadouUiState,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onUpdateNotifications: (NotificationSettings) -> Unit,
    onUpdateClubCrest: (Uri) -> Unit,
    onResetClubCrest: () -> Unit,
    onChangeMasterPassword: (String, String) -> Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalSabadouColors.current
    val context = LocalContext.current
    val isDirector = uiState.session.role == SessionRole.DIRECTOR
    val notif = uiState.session.notifications

    var showChangePasswordDialog by remember { mutableStateOf(false) }

    val crestPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onUpdateClubCrest(uri)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onUpdateNotifications(notif.copy(channelPush = granted))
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
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. MEU DESEMPENHO (Jogador — somente visualização)
            if (!isDirector && uiState.loggedInPlayer != null) {
                val me = uiState.loggedInPlayer!!
                val myPositions = TeamDrawEngine.playerAllPositions(uiState.players, me.id)

                item {
                    SectionHeader(
                        title = "Meu Desempenho",
                        subtitle = "Histórico individual & perfil"
                    )
                    Spacer(Modifier.height(10.dp))
                    SportCard(borderColor = colors.accentRed.copy(alpha = 0.55f)) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PlayerAvatar(
                                    name = me.name,
                                    photoPath = me.photoUrl,
                                    size = 58.dp,
                                    fontSize = 20.sp
                                )
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = me.name,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = me.linkedEmail ?: "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    StarRatingBadge(stars = me.stars, compact = false)
                                }
                            }

                            HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.6f))

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                myPositions.forEach { stat ->
                                    Surface(
                                        color = colors.cardElevatedBg,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, colors.borderSubtle)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = stat.category.title.uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.textSecondary
                                            )
                                            Row(
                                                verticalAlignment = Alignment.Bottom,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = "${stat.value}",
                                                    fontFamily = BarlowCondensedFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 22.sp,
                                                    color = colors.textPrimary
                                                )
                                                Text(
                                                    text = "${stat.position}º lugar",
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

            // 2. APARÊNCIA (3 temas)
            item {
                SectionHeader(
                    title = "Aparência",
                    subtitle = "Escolha a paleta visual do aplicativo"
                )
                Spacer(Modifier.height(10.dp))
                SportCard {
                    Column(modifier = Modifier.padding(12.dp)) {
                        AppThemeMode.entries.forEachIndexed { idx, mode ->
                            val selected = uiState.session.themeMode == mode
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSetThemeMode(mode) }
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = { onSetThemeMode(mode) },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = colors.accentRed
                                    )
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = mode.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                                ThemePreviewSwatch(mode)
                            }
                            if (idx < AppThemeMode.entries.lastIndex) {
                                HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.4f))
                            }
                        }
                    }
                }
            }

            // 3. NOTIFICAÇÕES GRANULARES
            item {
                SectionHeader(
                    title = "Notificações",
                    subtitle = "Controle individual de gatilhos e canais"
                )
                Spacer(Modifier.height(10.dp))
                SportCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "GATILHOS DA PELADA",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accentRed
                        )
                        NotificationSwitchRow(
                            label = "Aviso de Enquete / Sorteio liberado",
                            checked = notif.notifyPollOpened,
                            onCheckedChange = {
                                onUpdateNotifications(notif.copy(notifyPollOpened = it))
                            }
                        )
                        NotificationSwitchRow(
                            label = "Aviso de Times Lançados",
                            checked = notif.notifyTeamsPublished,
                            onCheckedChange = {
                                onUpdateNotifications(notif.copy(notifyTeamsPublished = it))
                            }
                        )
                        NotificationSwitchRow(
                            label = "Resumo pós-rodada",
                            checked = notif.notifyPostRoundSummary,
                            onCheckedChange = {
                                onUpdateNotifications(notif.copy(notifyPostRoundSummary = it))
                            }
                        )

                        Spacer(Modifier.height(4.dp))
                        HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.5f))
                        Spacer(Modifier.height(4.dp))

                        Text(
                            text = "CANAIS DE ENVIO",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accentRed
                        )
                        NotificationSwitchRow(
                            label = "Push no Celular",
                            checked = notif.channelPush,
                            onCheckedChange = { enabled ->
                                if (enabled &&
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !SabadouNotificationHelper.hasNotificationPermission(context)
                                ) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onUpdateNotifications(notif.copy(channelPush = enabled))
                                }
                            }
                        )
                        NotificationSwitchRow(
                            label = "E-mail",
                            checked = notif.channelEmail,
                            onCheckedChange = {
                                onUpdateNotifications(notif.copy(channelEmail = it))
                            }
                        )
                        NotificationSwitchRow(
                            label = "WhatsApp",
                            checked = notif.channelWhatsapp,
                            onCheckedChange = {
                                onUpdateNotifications(notif.copy(channelWhatsapp = it))
                            }
                        )

                        if (notif.channelWhatsapp) {
                            Spacer(Modifier.height(4.dp))
                            OutlinedTextField(
                                value = notif.whatsappNumber,
                                onValueChange = { raw ->
                                    val digits = raw.filter { it.isDigit() }.take(13)
                                    onUpdateNotifications(notif.copy(whatsappNumber = digits))
                                },
                                label = { Text("WhatsApp com DDD (ex: 11999998888)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(6.dp))
                            Button(
                                onClick = {
                                    val digits = notif.whatsappNumber.filter { it.isDigit() }
                                    val phone = if (digits.length in 10..11) "55$digits" else digits
                                    val msg = URLEncoder.encode(
                                        "Fala boleiro! Convite oficial do Sabadou FC: confira a convocação e os rankings da semana no app!",
                                        "UTF-8"
                                    )
                                    val url = if (phone.isNotBlank()) {
                                        "https://wa.me/$phone?text=$msg"
                                    } else {
                                        "https://wa.me/?text=$msg"
                                    }
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.positiveGreen)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = null,
                                    tint = SabadouPureWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Compartilhar via WhatsApp (wa.me)", color = SabadouPureWhite)
                            }
                        }
                    }
                }
            }

            // 4. SEGURANÇA & IDENTIDADE (Exclusivo Diretoria)
            if (isDirector) {
                item {
                    SectionHeader(
                        title = "Segurança & Identidade",
                        subtitle = "Controles exclusivos da Diretoria"
                    )
                    Spacer(Modifier.height(10.dp))
                    SportCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                ClubCrestLogo(
                                    customCrestPath = uiState.clubConfig.customCrestUrl,
                                    size = 64.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Escudo Oficial do Clube",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "Exibido no Login, Menu Lateral e Home.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        crestPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Enviar PNG/JPG", maxLines = 1)
                                }
                                if (uiState.clubConfig.customCrestUrl != null) {
                                    OutlinedButton(
                                        onClick = onResetClubCrest,
                                        modifier = Modifier.weight(0.9f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Padrão", maxLines = 1)
                                    }
                                }
                            }

                            HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.5f))

                            Button(
                                onClick = { showChangePasswordDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("change_master_password_button"),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accentRed)
                            ) {
                                Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Alterar Senha Mestra da Diretoria", color = SabadouPureWhite)
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showChangePasswordDialog) {
        var currentPwd by remember { mutableStateOf("") }
        var newPwd by remember { mutableStateOf("") }
        var confirmPwd by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showChangePasswordDialog = false },
            title = { Text("Alterar Senha Mestra") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = currentPwd,
                        onValueChange = { currentPwd = it; error = null },
                        label = { Text("Senha atual") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPwd,
                        onValueChange = { newPwd = it; error = null },
                        label = { Text("Nova senha (mín. 4 dígitos)") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPwd,
                        onValueChange = { confirmPwd = it; error = null },
                        label = { Text("Confirmar nova senha") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (error != null) {
                        Text(
                            text = error!!,
                            color = colors.accentRed,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            newPwd.length < 4 -> error = "A nova senha deve ter pelo menos 4 caracteres."
                            newPwd != confirmPwd -> error = "A confirmação não confere."
                            !onChangeMasterPassword(currentPwd, newPwd) -> error = "Senha atual incorreta."
                            else -> showChangePasswordDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentRed)
                ) {
                    Text("Salvar", color = SabadouPureWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showChangePasswordDialog = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun NotificationSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalSabadouColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textPrimary,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (checked) "Sim" else "Não",
                style = MaterialTheme.typography.labelMedium,
                color = if (checked) colors.positiveGreen else colors.textSecondary
            )
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = SabadouPureWhite,
                    checkedTrackColor = colors.accentRed
                )
            )
        }
    }
}

@Composable
private fun ThemePreviewSwatch(mode: AppThemeMode) {
    val (bg, accent) = when (mode) {
        AppThemeMode.CLASSIC_SABADOU -> SabadouNavyDeep to Color(0xFFE11D2E)
        AppThemeMode.DARK_GRAPHITE -> Color(0xFF0F1115) to Color(0xFF94A7CE)
        AppThemeMode.LIGHT -> Color(0xFFF4F6FA) to Color(0xFF132054)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(bg)
        )
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(accent)
        )
    }
}
