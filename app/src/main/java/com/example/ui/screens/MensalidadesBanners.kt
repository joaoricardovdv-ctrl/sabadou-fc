package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.SportCard
import com.example.ui.theme.LocalSabadouColors
import com.example.ui.theme.SabadouPureWhite

@Composable
internal fun PlayerDuesAlertBanner(
    monthLabel: String,
    pixKey: String,
    debtorBadge: String?,
    onCopyPix: () -> Unit,
    onOpenDues: () -> Unit
) {
    val colors = LocalSabadouColors.current
    SportCard(
        modifier = Modifier
            .testTag("player_dues_home_banner")
            .clickable(onClick = onOpenDues),
        borderColor = colors.accentRed.copy(alpha = 0.8f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = colors.accentRed.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.WarningAmber,
                        contentDescription = null,
                        tint = colors.accentRed,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "MENSALIDADE PENDENTE",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.accentRed
                        )
                        if (!debtorBadge.isNullOrBlank()) {
                            Surface(
                                color = colors.drawAmber.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = debtorBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.drawAmber,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "Sua mensalidade de $monthLabel está em aberto.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textPrimary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (pixKey.isNotBlank()) {
                    OutlinedButton(
                        onClick = onCopyPix,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("home_banner_copy_pix_button"),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, colors.accentRed.copy(alpha = 0.65f))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = null,
                            tint = colors.accentRed,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Copiar Pix",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.accentRed,
                            maxLines = 1
                        )
                    }
                }
                Button(
                    onClick = onOpenDues,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .testTag("home_banner_open_dues_button"),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentRed)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Payments,
                        contentDescription = null,
                        tint = SabadouPureWhite,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Mensalidades",
                        style = MaterialTheme.typography.labelLarge,
                        color = SabadouPureWhite,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
internal fun DirectorDuesSummaryBanner(
    monthLabel: String,
    pendingCount: Int,
    paidCount: Int,
    onOpenDues: () -> Unit
) {
    val colors = LocalSabadouColors.current
    val playersWord = if (pendingCount == 1) "jogador" else "jogadores"

    SportCard(
        modifier = Modifier
            .testTag("director_dues_home_banner")
            .clickable(onClick = onOpenDues),
        borderColor = colors.accentRed.copy(alpha = 0.7f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = colors.accentRed.copy(alpha = 0.16f),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Payments,
                    contentDescription = null,
                    tint = colors.accentRed,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$pendingCount $playersWord com mensalidade pendente neste mês",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                Text(
                    text = "$monthLabel • $paidCount pago(s) • Toque para gerenciar e cobrar",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Abrir Mensalidades",
                tint = colors.accentRed,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
