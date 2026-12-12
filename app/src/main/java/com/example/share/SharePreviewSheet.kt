package com.example.share

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.components.ClubCrestLogo
import com.example.ui.components.resolveImageModel
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.LocalSabadouColors
import com.example.ui.theme.SabadouIceBlue
import com.example.ui.theme.SabadouNavyCard
import com.example.ui.theme.SabadouNavyDeep
import com.example.ui.theme.SabadouNavyPrimary
import com.example.ui.theme.SabadouPureWhite
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SharePreviewSheet(
    payload: ShareContentPayload,
    onDismiss: () -> Unit
) {
    val colors = LocalSabadouColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var caption by remember(payload) { mutableStateOf(payload.defaultCaption) }
    var isGenerating by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.cardBg,
        contentColor = colors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "COMPARTILHAR • SABADOU FC",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
            Text(
                text = "Arte gerada automaticamente com os dados oficiais para postar no WhatsApp, Instagram ou Status.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )

            // Live Visual Preview of the Poster Card
            ShareArtCardPreview(payload = payload)

            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it },
                label = { Text("Descrição da postagem (editável)") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Sabadou FC", caption))
                        Toast.makeText(context, "Descrição copiada!", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier
                        .weight(0.9f)
                        .height(50.dp)
                        .testTag("copy_share_caption_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Copiar Texto", maxLines = 1)
                }

                Button(
                    onClick = {
                        isGenerating = true
                        scope.launch {
                            runCatching {
                                ShareArtGenerator.sharePayloadAsImageAndText(context, payload, caption)
                            }.onFailure {
                                Toast.makeText(
                                    context,
                                    "Não foi possível compartilhar a arte agora.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            isGenerating = false
                        }
                    },
                    enabled = !isGenerating,
                    modifier = Modifier
                        .weight(1.2f)
                        .height(50.dp)
                        .testTag("share_art_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentRed)
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = SabadouPureWhite,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            tint = SabadouPureWhite,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Compartilhar Arte", color = SabadouPureWhite, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareArtCardPreview(payload: ShareContentPayload) {
    val colors = LocalSabadouColors.current
    val heroModel = resolveImageModel(payload.heroPhotoUrl)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.5.dp, colors.accentRed.copy(alpha = 0.65f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(SabadouNavyPrimary, SabadouNavyDeep)
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ClubCrestLogo(
                        customCrestPath = payload.customCrestUrl,
                        size = 40.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SABADOU FOOTBALL CLUB",
                            fontFamily = BarlowCondensedFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = SabadouPureWhite
                        )
                        Text(
                            text = payload.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = SabadouIceBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        color = colors.accentRed,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = payload.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = SabadouPureWhite,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                if (heroModel != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        AsyncImage(
                            model = heroModel,
                            contentDescription = payload.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, SabadouNavyDeep.copy(alpha = 0.72f))
                                    )
                                )
                        )
                    }
                }

                Column {
                    Text(
                        text = payload.title,
                        fontFamily = BarlowCondensedFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        color = SabadouPureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!payload.statHighlight.isNullOrBlank()) {
                        Text(
                            text = payload.statHighlight,
                            fontFamily = BarlowCondensedFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = colors.starGold
                        )
                    }
                }

                if (payload.rows.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        payload.rows.take(5).forEach { row ->
                            Surface(
                                color = SabadouNavyCard,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = row.rankOrBadge,
                                        fontFamily = BarlowCondensedFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = colors.starGold,
                                        modifier = Modifier.width(44.dp)
                                    )
                                    Text(
                                        text = row.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SabadouPureWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = row.trailingValue,
                                        fontFamily = BarlowCondensedFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = SabadouIceBlue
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
