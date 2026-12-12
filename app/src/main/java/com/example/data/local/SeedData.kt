package com.example.data.local

import com.example.data.model.ClubConfig
import com.example.data.model.ClubHighlights
import com.example.data.model.DrawStage
import com.example.data.model.DuesConfig
import com.example.data.model.MatchSummary
import com.example.data.model.Player
import com.example.data.model.WeeklyDrawState

object SeedData {

    private val OFFICIAL_ROSTER_NAMES = listOf(
        "Sostinho",
        "Arthur",
        "Bruno Barbosa",
        "Bruno Henrique",
        "Kadu",
        "Heytor",
        "Ricardo",
        "Marconi",
        "Marinho",
        "Murilo",
        "Gabriel",
        "Socó",
        "Sostenes Pai",
        "Wellington",
        "Andrezinho",
        "Brito",
        "Sorriso",
        "Henryque",
        "Otavio",
        "Raul",
        "Macaxeira",
        "Pedrinho",
        "Poli",
        "Rafael",
        "Sanderson",
        "Tarcísio",
        "Tony",
        "Will"
    )

    fun initialPlayers(): List<Player> = OFFICIAL_ROSTER_NAMES.mapIndexed { index, name ->
        Player(
            id = (index + 1).toLong(),
            name = name,
            stars = 3.5f,
            linkedEmail = null,
            photoUrl = null,
            goals = 0,
            assists = 0,
            wins = 0,
            draws = 0,
            losses = 0,
            paidUntilMonth = null,
            planType = "MENSAL",
            debtorBadge = null,
            whatsapp = null
        )
    }

    fun initialHighlights(): ClubHighlights = ClubHighlights(
        id = 1,
        roundLabel = "Rodada #1 • Sábado",
        topScorerOfDayId = null,
        topAssistOfDayId = null,
        mvpOfDayId = null
    )

    fun initialDrawState(): WeeklyDrawState = WeeklyDrawState(
        id = 1,
        stage = DrawStage.AWAITING_RELEASE
    )

    fun initialMatchSummary(): MatchSummary = MatchSummary(
        id = 1L,
        sorteioId = 1,
        roundLabel = "Rodada #1 • Sábado"
    )

    fun initialClubConfig(): ClubConfig = ClubConfig(
        id = 1,
        clubName = "Sabadou Football Club",
        customCrestUrl = null,
        masterPassword = "123456"
    )

    fun initialDuesConfig(): DuesConfig = DuesConfig(
        id = 1,
        title = "MENSALIDADE SABADOU FC",
        description = "Valor: R$ 40,00 | Vencimento até dia 10 de cada mês. Envie o comprovante após o pagamento.",
        pixKey = "pix@sabadoufc.com.br",
        billingMessageTemplate = "Fala {nome}! Passando para lembrar que a mensalidade de {mes} do Sabadou FC está em aberto. Chave Pix: {pix}"
    )
}
