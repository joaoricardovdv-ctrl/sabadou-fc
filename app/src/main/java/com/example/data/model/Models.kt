package com.example.data.model

import com.example.ui.theme.AppThemeMode

enum class SessionRole {
    NONE,
    DIRECTOR,
    PLAYER
}

enum class DrawStage {
    AWAITING_RELEASE,
    POLL_OPEN,
    DRAFT_TEAMS,
    MATCH_DAY_PUBLISHED
}

enum class RankingCategory(
    val title: String,
    val shortUnit: String,
    val pluralUnit: String
) {
    GOALS("Artilharia", "gol", "gols"),
    ASSISTS("Assistências", "assist.", "assist."),
    WINS("Vitórias", "vit.", "vitórias"),
    DRAWS("Empates", "emp.", "empates"),
    LOSSES("Derrotas", "der.", "derrotas")
}

enum class AppDestination(val route: String, val label: String) {
    HOME("home", "Home"),
    PLAYERS("players", "Jogadores"),
    GOALS("goals", "Artilharia"),
    ASSISTS("assists", "Assistências"),
    WINS("wins", "Vitórias"),
    LOSSES("losses", "Derrotas"),
    DRAWS("draws", "Empates"),
    DRAW_MATCH("draw_match", "Sorteio"),
    MATCH_SUMMARY("match_summary", "Súmula"),
    DUES("mensalidades", "Mensalidades"),
    SETTINGS("settings", "Configurações")
}

data class Player(
    val id: Long = 0L,
    val name: String,
    val stars: Float,
    val linkedEmail: String? = null,
    val photoUrl: String? = null,
    val goals: Int = 0,
    val assists: Int = 0,
    val wins: Int = 0,
    val draws: Int = 0,
    val losses: Int = 0,
    val paidUntilMonth: String? = null,
    val planType: String = "MENSAL",
    val debtorBadge: String? = null,
    val whatsapp: String? = null
)

data class ClubHighlights(
    val id: Int = 1,
    val roundLabel: String = "Rodada #18 • Sábado",
    val teamOfTheWeekPhotoUrl: String? = null,
    val topScorerOfDayId: Long? = null,
    val topScorerPhotoUrl: String? = null,
    val topAssistOfDayId: Long? = null,
    val topAssistPhotoUrl: String? = null,
    val mvpOfDayId: Long? = null,
    val mvpPhotoUrl: String? = null
)

data class WeeklyDrawState(
    val id: Int = 1,
    val stage: DrawStage = DrawStage.AWAITING_RELEASE,
    val pollQuestion: String = "Sabadou às 16h — Quem vai?",
    val yesButtonText: String = "Sim",
    val noButtonText: String = "Não",
    val votes: Map<Long, Boolean> = emptyMap(),
    val guests: List<GuestParticipant> = emptyList(),
    val teams: List<MatchTeam> = emptyList(),
    val reserves: List<String> = emptyList()
)

data class WeeklyGuestHighlight(
    val guestId: String,
    val name: String,
    val stars: Float = 3.0f,
    val goalsInRound: Int = 0,
    val assistsInRound: Int = 0
)

data class HighlightDisplaySubject(
    val name: String,
    val photoUrl: String?,
    val stars: Float,
    val isGuest: Boolean,
    val playerId: Long? = null,
    val guestId: String? = null,
    val weeklyGoals: Int = 0,
    val weeklyAssists: Int = 0
)

data class MatchSummary(
    val id: Long = 1L,
    val sorteioId: Int = 1,
    val roundLabel: String = "Rodada #18 • Sábado",
    val teams: List<MatchTeam> = emptyList(),
    val playerGoals: Map<Long, Int> = emptyMap(),
    val playerAssists: Map<Long, Int> = emptyMap(),
    val guestGoals: Map<String, Int> = emptyMap(),
    val guestAssists: Map<String, Int> = emptyMap(),
    val guestSnapshot: List<GuestParticipant> = emptyList(),
    val topScorerGuest: WeeklyGuestHighlight? = null,
    val topAssistGuest: WeeklyGuestHighlight? = null,
    val mvpGuest: WeeklyGuestHighlight? = null,
    val finalized: Boolean = false
)

data class ClubConfig(
    val id: Int = 1,
    val clubName: String = "Sabadou Football Club",
    val customCrestUrl: String? = null,
    val masterPassword: String = "123456"
)

data class DuesConfig(
    val id: Int = 1,
    val title: String = "MENSALIDADE SABADOU FC",
    val description: String = "Valor: R$ 40,00 | Vencimento até dia 10 de cada mês. Envie o comprovante após o pagamento.",
    val pixKey: String = "pix@sabadoufc.com.br",
    val billingMessageTemplate: String = "Fala {nome}! Passando para lembrar que a mensalidade de {mes} do Sabadou FC está em aberto. Chave Pix: {pix}"
)

data class GuestParticipant(
    val id: String,
    val name: String,
    val stars: Float
)

data class MatchTeam(
    val id: String,
    val name: String,
    val memberKeys: List<String>, // "P:<playerId>" or "G:<guestId>"
    val wins: Int = 0,
    val draws: Int = 0,
    val losses: Int = 0
)

data class GoogleAuthAccount(
    val uid: String,
    val displayName: String,
    val email: String
)

data class PlayerRankPosition(
    val category: RankingCategory,
    val value: Int,
    val position: Int,
    val totalPlayers: Int
)

data class NotificationSettings(
    val notifyPollOpened: Boolean = true,
    val notifyTeamsPublished: Boolean = true,
    val notifyPostRoundSummary: Boolean = true,
    val channelPush: Boolean = true,
    val channelEmail: Boolean = false,
    val channelWhatsapp: Boolean = false,
    val whatsappNumber: String = ""
)

data class UserSessionState(
    val role: SessionRole = SessionRole.NONE,
    val loggedInPlayerId: Long? = null,
    val themeMode: AppThemeMode = AppThemeMode.CLASSIC_SABADOU,
    val failedDirectorAttempts: Int = 0,
    val directorLockoutUntilMs: Long = 0L,
    val notifications: NotificationSettings = NotificationSettings(),
    val seenTeamsSignature: String = "",
    val dismissedPollSignature: String = "",
    val dismissedDuesPopupSignature: String = "",
    val notifiedEventSignature: String = ""
)
