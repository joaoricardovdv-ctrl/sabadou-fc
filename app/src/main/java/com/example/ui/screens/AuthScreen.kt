package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.data.model.GoogleAuthAccount
import com.example.data.model.Player
import com.example.ui.SabadouUiState
import com.example.ui.components.ClubCrestLogo
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.SportCard
import com.example.ui.components.StarRatingBadge
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.LocalSabadouColors
import com.example.ui.theme.SabadouNavyDeep
import com.example.ui.theme.SabadouNavyPrimary
import com.example.ui.theme.SabadouPureWhite
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun AuthScreen(
    uiState: SabadouUiState,
    onDirectorLogin: (String) -> Unit,
    onGoogleAuthenticated: (GoogleAuthAccount) -> Unit,
    onAuthError: (String) -> Unit,
    onClaimPlayerSlot: (Long) -> Unit,
    onCancelClaim: () -> Unit,
    onClearError: () -> Unit
) {
    val colors = LocalSabadouColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val pendingAccount = uiState.pendingGoogleAccount

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Jogador, 1 = Diretoria
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var isGoogleLoading by remember { mutableStateOf(false) }
    var playerToConfirm by remember { mutableStateOf<Player?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        SabadouNavyPrimary,
                        colors.screenBg,
                        SabadouNavyDeep
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        if (pendingAccount != null) {
            // Step 2 of Player Claim Flow: Choose available profile from Vagas Livres
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(onClick = onCancelClaim) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar",
                            tint = SabadouPureWhite
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "REIVINDICAR VAGA",
                            style = MaterialTheme.typography.headlineMedium,
                            color = SabadouPureWhite
                        )
                        Text(
                            text = "Conectado como ${pendingAccount.email}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                SportCard {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SportsSoccer,
                            contentDescription = null,
                            tint = colors.accentRed,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Selecione seu nome na lista de vagas livres cadastradas pela diretoria. Nos próximos acessos você entrará direto na Home.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                val available = uiState.availableSlots
                if (available.isEmpty()) {
                    SportCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Nenhuma vaga livre disponível",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Peça à diretoria para criar uma nova vaga ou desconectar um perfil antigo na aba Jogadores.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    Text(
                        text = "${available.size} VAGAS LIVRES DISPONÍVEIS",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(available, key = { it.id }) { player ->
                            SportCard(
                                modifier = Modifier
                                    .testTag("claim_slot_${player.id}")
                                    .clickable { playerToConfirm = player }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PlayerAvatar(name = player.name, photoPath = player.photoUrl)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = player.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = "${player.goals} gols • ${player.wins} vitórias",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                    StarRatingBadge(stars = player.stars)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Main Login Screen
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 520.dp)
                    .align(Alignment.Center)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ClubCrestLogo(
                    customCrestPath = uiState.clubConfig.customCrestUrl,
                    size = 132.dp
                )

                Spacer(Modifier.height(16.dp))

                Text(
                    text = "SABADOU FOOTBALL CLUB",
                    fontFamily = BarlowCondensedFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 32.sp,
                    letterSpacing = 1.sp,
                    color = SabadouPureWhite,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "GESTÃO OFICIAL DA PELADA • SABADOU FC",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Spacer(Modifier.height(28.dp))

                SportCard {
                    Column(modifier = Modifier.padding(18.dp)) {
                        TabRow(
                            selectedTabIndex = selectedTab,
                            containerColor = Color.Transparent,
                            contentColor = colors.textPrimary,
                            indicator = { tabPositions ->
                                TabRowDefaults.SecondaryIndicator(
                                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                    color = colors.accentRed
                                )
                            }
                        ) {
                            Tab(
                                selected = selectedTab == 0,
                                onClick = {
                                    selectedTab = 0
                                    onClearError()
                                },
                                modifier = Modifier.testTag("tab_login_jogador"),
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.Person,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Atleta")
                                    }
                                }
                            )
                            Tab(
                                selected = selectedTab == 1,
                                onClick = {
                                    selectedTab = 1
                                    onClearError()
                                },
                                modifier = Modifier.testTag("tab_login_diretoria"),
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.AdminPanelSettings,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Diretoria")
                                    }
                                }
                            )
                        }

                        Spacer(Modifier.height(20.dp))

                        if (selectedTab == 0) {
                            Text(
                                text = "Acesso do Jogador",
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.textPrimary
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Entre com a Conta Google do seu celular para entrar direto ou vincular sua vaga pela primeira vez.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )

                            Spacer(Modifier.height(20.dp))

                            Button(
                                onClick = {
                                    onClearError()
                                    val activity = context.findActivity()
                                    if (activity == null) {
                                        onAuthError("Não foi possível iniciar o seletor Google nesta tela.")
                                        return@Button
                                    }
                                    val clientId = try {
                                        context.getString(R.string.default_web_client_id)
                                    } catch (_: Exception) {
                                        onAuthError("Configuração Google Sign-In ausente (default_web_client_id).")
                                        return@Button
                                    }
                                    isGoogleLoading = true
                                    val signInOption = GetSignInWithGoogleOption.Builder(
                                        serverClientId = clientId
                                    ).build()
                                    val request = GetCredentialRequest.Builder()
                                        .addCredentialOption(signInOption)
                                        .build()

                                    scope.launch {
                                        try {
                                            val result = credentialManager.getCredential(activity, request)
                                            val cred = result.credential
                                            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                                                val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                                                val authResult = Firebase.auth.signInWithCredential(
                                                    GoogleAuthProvider.getCredential(googleCred.idToken, null)
                                                ).await()
                                                val user = authResult.user
                                                val email = user?.email ?: googleCred.id
                                                val name = user?.displayName
                                                    ?: googleCred.displayName
                                                    ?: email.substringBefore("@")
                                                val uid = user?.uid ?: googleCred.id
                                                isGoogleLoading = false
                                                onGoogleAuthenticated(
                                                    GoogleAuthAccount(
                                                        uid = uid,
                                                        displayName = name,
                                                        email = email
                                                    )
                                                )
                                            } else {
                                                isGoogleLoading = false
                                                onAuthError("Tipo de credencial Google inesperado.")
                                            }
                                        } catch (e: GetCredentialCancellationException) {
                                            Log.w("Auth", "Google Sign-In cancelled or dismissed: ${e.message}", e)
                                            isGoogleLoading = false
                                        } catch (e: NoCredentialException) {
                                            Log.w("Auth", "No Google account available on device: ${e.message}", e)
                                            isGoogleLoading = false
                                            onAuthError("Nenhuma Conta Google encontrada neste aparelho. Adicione uma conta nas configurações do celular.")
                                        } catch (e: Exception) {
                                            Log.e("Auth", "Google Sign-In failed", e)
                                            isGoogleLoading = false
                                            onAuthError(e.localizedMessage ?: "Falha ao entrar com Google.")
                                        }
                                    }
                                },
                                enabled = !isGoogleLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("google_login_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accentRed,
                                    contentColor = SabadouPureWhite
                                )
                            ) {
                                if (isGoogleLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = SabadouPureWhite,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.AccountCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = "ENTRAR COM GOOGLE",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }

                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "${uiState.availableSlots.size} vagas disponíveis aguardando vínculo",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            )
                        } else {
                            Text(
                                text = "Acesso Restrito • Diretoria",
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.textPrimary
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Informe a Senha Mestra para gerenciar elenco, fotos, sorteios, súmula e rankings. (Padrão inicial: 123456)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )

                            Spacer(Modifier.height(16.dp))

                            OutlinedTextField(
                                value = password,
                                onValueChange = {
                                    password = it
                                    onClearError()
                                },
                                label = { Text("Senha Mestra") },
                                leadingIcon = {
                                    Icon(Icons.Filled.Lock, contentDescription = null)
                                },
                                trailingIcon = {
                                    IconButton(onClick = { showPassword = !showPassword }) {
                                        Icon(
                                            imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                            contentDescription = if (showPassword) "Ocultar senha" else "Mostrar senha"
                                        )
                                    }
                                },
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("director_password_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = colors.accentRed,
                                    unfocusedBorderColor = colors.borderSubtle,
                                    focusedTextColor = colors.textPrimary,
                                    unfocusedTextColor = colors.textPrimary
                                )
                            )

                            Spacer(Modifier.height(16.dp))

                            val isLocked = uiState.lockoutRemainingSeconds > 0
                            Button(
                                onClick = { onDirectorLogin(password) },
                                enabled = !isLocked && password.isNotBlank(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("director_login_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accentRed,
                                    contentColor = SabadouPureWhite
                                )
                            ) {
                                Text(
                                    text = if (isLocked) {
                                        "BLOQUEADO (${uiState.lockoutRemainingSeconds}s)"
                                    } else {
                                        "ENTRAR COMO DIRETORIA"
                                    },
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        if (!uiState.authError.isNullOrBlank()) {
                            Spacer(Modifier.height(14.dp))
                            Surface(
                                color = colors.accentRed.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, colors.accentRed.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = uiState.authError,
                                    color = colors.textPrimary,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Confirmation dialog before claiming player profile
    playerToConfirm?.let { player ->
        AlertDialog(
            onDismissRequest = { playerToConfirm = null },
            title = { Text("Confirmar identidade") },
            text = {
                Text(
                    "Você é ${player.name}? Sua Conta Google (${pendingAccount?.email}) ficará vinculada a esta vaga para acessos futuros."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = player.id
                        playerToConfirm = null
                        onClaimPlayerSlot(id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentRed)
                ) {
                    Text("Sim, sou eu", color = SabadouPureWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { playerToConfirm = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
