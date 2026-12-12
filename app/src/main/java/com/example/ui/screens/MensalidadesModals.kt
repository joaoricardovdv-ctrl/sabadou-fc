package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DuesConfig
import com.example.data.model.Player
import com.example.domain.DuesEngine
import com.example.domain.PlayerDuesStatus
import com.example.ui.components.PlayerAvatar
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.LocalSabadouColors
import com.example.ui.theme.SabadouPureWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditDuesConfigSheet(
    config: DuesConfig,
    onDismiss: () -> Unit,
    onSave: (title: String, description: String, pixKey: String, template: String) -> Unit
) {
    val colors = LocalSabadouColors.current
    var title by remember(config) { mutableStateOf(config.title) }
    var description by remember(config) { mutableStateOf(config.description) }
    var pixKey by remember(config) { mutableStateOf(config.pixKey) }
    var template by remember(config) { mutableStateOf(config.billingMessageTemplate) }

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
                .padding(bottom = 28.dp)
                .testTag("edit_dues_config_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "EDITAR AVISO E CHAVE PIX",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
            Text(
                text = "Personalize as informações exibidas no topo da página Mensalidades e o texto padrão de cobrança.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Título em destaque") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dues_config_title_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Descrição (valor, vencimento e regras)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dues_config_desc_input")
            )

            OutlinedTextField(
                value = pixKey,
                onValueChange = { pixKey = it },
                label = { Text("Chave Pix") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dues_config_pix_input")
            )

            OutlinedTextField(
                value = template,
                onValueChange = { template = it },
                label = { Text("Modelo de mensagem de cobrança") },
                supportingText = {
                    Text("Use {nome}, {mes} e {pix} para preenchimento automático.")
                },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dues_config_template_input")
            )

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = { onSave(title, description, pixKey, template) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_dues_config_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accentRed)
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, tint = SabadouPureWhite)
                Spacer(Modifier.width(8.dp))
                Text("SALVAR CONFIGURAÇÕES", color = SabadouPureWhite)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlayerDuesActionSheet(
    player: Player,
    status: PlayerDuesStatus,
    duesConfig: DuesConfig,
    currentYm: String,
    onDismiss: () -> Unit,
    onMarkCurrentMonthPaid: () -> Unit,
    onMarkAdvanceMonthsPaid: (Int) -> Unit,
    onMarkFullYearPaid: () -> Unit,
    onReopenPending: () -> Unit,
    onSaveDebtorBadge: (String?) -> Unit,
    onSaveWhatsapp: (String?) -> Unit,
    onSendWhatsapp: (phone: String, message: String) -> Unit,
    onSendEmail: (message: String) -> Unit
) {
    val colors = LocalSabadouColors.current
    var advanceMonths by remember(player.id) { mutableIntStateOf(3) }
    var debtorBadgeText by remember(player.id, player.debtorBadge) {
        mutableStateOf(player.debtorBadge.orEmpty())
    }
    var whatsappText by remember(player.id, player.whatsapp) {
        mutableStateOf(player.whatsapp.orEmpty())
    }
    var billingMessage by remember(player.id, duesConfig, currentYm) {
        mutableStateOf(DuesEngine.renderBillingMessage(player, duesConfig, currentYm))
    }

    val advanceTargetLabel = remember(currentYm, advanceMonths) {
        DuesEngine.formatMonthShortPtBr(
            DuesEngine.computePaidUntilForAdvanceMonths(currentYm, advanceMonths)
        )
    }
    val annualTargetLabel = remember(currentYm) {
        DuesEngine.formatMonthShortPtBr(DuesEngine.computePaidUntilForFullYear(currentYm))
    }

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
                .padding(bottom = 32.dp)
                .testTag("player_dues_action_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Player Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PlayerAvatar(
                    name = player.name,
                    photoPath = player.photoUrl,
                    size = 52.dp,
                    borderColor = if (status.isPaid) colors.positiveGreen else colors.accentRed
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = player.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "${status.statusBadge} • ${status.detailSubtitle}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (status.isPaid) colors.positiveGreen else colors.accentRed
                    )
                    if (!player.linkedEmail.isNullOrBlank()) {
                        Text(
                            text = player.linkedEmail,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.5f))

            // 1. DAR BAIXA / PERÍODO
            Text(
                text = "BAIXA DE MENSALIDADE",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textSecondary
            )

            Button(
                onClick = onMarkCurrentMonthPaid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("dues_action_pay_current"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.positiveGreen)
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SabadouPureWhite)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Marcar Mês Atual Pago (${DuesEngine.formatMonthShortPtBr(currentYm)})",
                    color = SabadouPureWhite
                )
            }

            // Multi-months advance payment card
            Surface(
                color = colors.cardElevatedBg,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, colors.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pagar Adiantado (Multi-Meses)",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Ficará pago até $advanceTargetLabel",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.positiveGreen
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilledTonalIconButton(
                                onClick = { if (advanceMonths > 2) advanceMonths-- },
                                enabled = advanceMonths > 2,
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("dues_advance_dec")
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = "Diminuir meses", modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = "${advanceMonths}m",
                                fontFamily = BarlowCondensedFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = colors.textPrimary,
                                modifier = Modifier.testTag("dues_advance_count")
                            )
                            FilledTonalIconButton(
                                onClick = { if (advanceMonths < 11) advanceMonths++ },
                                enabled = advanceMonths < 11,
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("dues_advance_inc")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Aumentar meses", modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(2, 3, 4, 6).forEach { preset ->
                            FilterChip(
                                selected = advanceMonths == preset,
                                onClick = { advanceMonths = preset },
                                label = { Text("$preset meses") },
                                modifier = Modifier.testTag("dues_advance_preset_$preset"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.positiveGreen,
                                    selectedLabelColor = SabadouPureWhite
                                )
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { onMarkAdvanceMonthsPaid(advanceMonths) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("dues_action_pay_advance"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, colors.positiveGreen)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = null,
                            tint = colors.positiveGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Confirmar $advanceMonths Meses Adiantados",
                            color = colors.positiveGreen
                        )
                    }
                }
            }

            Button(
                onClick = onMarkFullYearPaid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("dues_action_pay_annual"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.starGold)
            ) {
                Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = colors.screenBg)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Marcar Ano Inteiro Pago (até $annualTargetLabel)",
                    color = colors.screenBg,
                    fontWeight = FontWeight.Bold
                )
            }

            if (status.isPaid) {
                OutlinedButton(
                    onClick = onReopenPending,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("dues_action_reopen"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.accentRed)
                ) {
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = null,
                        tint = colors.accentRed,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Reabrir Pendência", color = colors.accentRed)
                }
            }

            HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.5f))

            // 2. SELO / EMOJI DE "JOGOU DEVENDO"
            Text(
                text = "SELO / EMOJI DE PENDÊNCIA",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textSecondary
            )
            Text(
                text = "Exibido ao lado do atleta enquanto o mês estiver pendente e na lista do grupo.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DuesEngine.DEBTOR_BADGE_PRESETS.forEach { preset ->
                    FilterChip(
                        selected = debtorBadgeText == preset,
                        onClick = { debtorBadgeText = preset },
                        label = { Text(preset) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.drawAmber,
                            selectedLabelColor = colors.screenBg
                        )
                    )
                }
            }

            OutlinedTextField(
                value = debtorBadgeText,
                onValueChange = { debtorBadgeText = it },
                label = { Text("Selo personalizado (emoji + texto curto)") },
                placeholder = { Text("Ex: 💸 Jogou devendo") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dues_debtor_badge_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!player.debtorBadge.isNullOrBlank() || debtorBadgeText.isNotBlank()) {
                    TextButton(
                        onClick = {
                            debtorBadgeText = ""
                            onSaveDebtorBadge(null)
                        },
                        modifier = Modifier.testTag("clear_debtor_badge_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = null, tint = colors.accentRed, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Remover selo", color = colors.accentRed)
                    }
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = { onSaveDebtorBadge(debtorBadgeText) },
                    modifier = Modifier.testTag("save_debtor_badge_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.drawAmber)
                ) {
                    Text("Salvar Selo", color = colors.screenBg, fontWeight = FontWeight.Bold)
                }
            }

            HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.5f))

            // 3. COBRANÇA EM 1 CLIQUE (WHATSAPP & E-MAIL)
            Text(
                text = "COBRANÇA EM 1 CLIQUE",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = whatsappText,
                    onValueChange = { whatsappText = it },
                    label = { Text("WhatsApp do atleta (DDD + nº)") },
                    placeholder = { Text("Ex: 11999998888") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dues_whatsapp_input")
                )
                OutlinedButton(
                    onClick = { onSaveWhatsapp(whatsappText) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("save_whatsapp_button")
                ) {
                    Text("Salvar")
                }
            }

            OutlinedTextField(
                value = billingMessage,
                onValueChange = { billingMessage = it },
                label = { Text("Mensagem de cobrança (personalizável)") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dues_billing_msg_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onSendWhatsapp(whatsappText, billingMessage) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("charge_whatsapp_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.positiveGreen)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, tint = SabadouPureWhite, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("WhatsApp", color = SabadouPureWhite)
                }

                OutlinedButton(
                    onClick = { onSendEmail(billingMessage) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("charge_email_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.accentRed)
                ) {
                    Icon(Icons.Filled.Email, contentDescription = null, tint = colors.accentRed, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("E-mail", color = colors.accentRed)
                }
            }
        }
    }
}
