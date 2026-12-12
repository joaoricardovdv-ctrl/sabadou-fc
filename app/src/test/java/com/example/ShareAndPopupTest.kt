package com.example

import com.example.data.local.SeedData
import com.example.data.model.DrawStage
import com.example.data.model.MatchSummary
import com.example.data.model.MatchTeam
import com.example.data.model.RankingCategory
import com.example.data.model.SessionRole
import com.example.data.model.UserSessionState
import com.example.data.model.WeeklyDrawState
import com.example.domain.DuesEngine
import com.example.share.ShareCategory
import com.example.share.ShareContentFactory
import com.example.ui.HomePopupState
import com.example.ui.SabadouUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareAndPopupTest {

    @Test
    fun `unvoted player sees UnvotedPoll popup when poll is open`() {
        val players = SeedData.initialPlayers()
        val state = SabadouUiState(
            isReady = true,
            session = UserSessionState(
                role = SessionRole.PLAYER,
                loggedInPlayerId = players.first().id
            ),
            players = players,
            drawState = WeeklyDrawState(
                stage = DrawStage.POLL_OPEN,
                pollQuestion = "Quem vai sábado?",
                votes = mapOf(players[1].id to true)
            )
        )

        val popup = state.activeHomePopup
        assertTrue(popup is HomePopupState.UnvotedPoll)
        assertEquals(1, (popup as HomePopupState.UnvotedPoll).confirmedCount)
    }

    @Test
    fun `voted player does not see UnvotedPoll popup`() {
        val currentYm = DuesEngine.currentYearMonth()
        val players = SeedData.initialPlayers().map { it.copy(paidUntilMonth = currentYm) }
        val state = SabadouUiState(
            isReady = true,
            currentYearMonth = currentYm,
            session = UserSessionState(
                role = SessionRole.PLAYER,
                loggedInPlayerId = players.first().id
            ),
            players = players,
            drawState = WeeklyDrawState(
                stage = DrawStage.POLL_OPEN,
                pollQuestion = "Quem vai sábado?",
                votes = mapOf(players.first().id to true)
            )
        )

        assertEquals(HomePopupState.None, state.activeHomePopup)
    }

    @Test
    fun `player sees TeamsDrawnUnseen popup until signature is marked seen`() {
        val currentYm = DuesEngine.currentYearMonth()
        val players = SeedData.initialPlayers().map { it.copy(paidUntilMonth = currentYm) }
        val teams = listOf(
            MatchTeam(id = "t1", name = "Time Azul", memberKeys = listOf("P:${players.first().id}")),
            MatchTeam(id = "t2", name = "Time Vermelho", memberKeys = listOf("P:${players[1].id}"))
        )
        val baseState = SabadouUiState(
            isReady = true,
            currentYearMonth = currentYm,
            session = UserSessionState(
                role = SessionRole.PLAYER,
                loggedInPlayerId = players.first().id
            ),
            players = players,
            drawState = WeeklyDrawState(stage = DrawStage.MATCH_DAY_PUBLISHED, teams = teams),
            matchSummary = MatchSummary(roundLabel = "Sábado • 08/12", teams = teams)
        )

        val popup = baseState.activeHomePopup
        assertTrue(popup is HomePopupState.TeamsDrawnUnseen)
        val teamsPopup = popup as HomePopupState.TeamsDrawnUnseen
        assertEquals("Time Azul", teamsPopup.playerTeamName)

        val seenState = baseState.copy(
            session = baseState.session.copy(seenTeamsSignature = teamsPopup.signature)
        )
        assertEquals(HomePopupState.None, seenState.activeHomePopup)
    }

    @Test
    fun `director never sees player Home action popups`() {
        val currentYm = DuesEngine.currentYearMonth()
        val players = SeedData.initialPlayers().map { it.copy(paidUntilMonth = currentYm) }
        val state = SabadouUiState(
            isReady = true,
            currentYearMonth = currentYm,
            session = UserSessionState(role = SessionRole.DIRECTOR),
            players = players,
            drawState = WeeklyDrawState(stage = DrawStage.POLL_OPEN)
        )
        assertEquals(HomePopupState.None, state.activeHomePopup)
    }

    @Test
    fun `share content factory builds captions and rows for highlights and rankings`() {
        val players = SeedData.initialPlayers()
        val highlights = SeedData.initialHighlights().copy(
            topScorerOfDayId = players[0].id,
            topAssistOfDayId = players[1].id,
            mvpOfDayId = players[2].id
        )
        val summary = MatchSummary(
            roundLabel = "Rodada #19 • Sábado",
            teams = listOf(
                MatchTeam(
                    id = "t1",
                    name = "Time Azul",
                    memberKeys = listOf("P:${players[0].id}", "P:${players[1].id}"),
                    wins = 3,
                    draws = 1,
                    losses = 0
                ),
                MatchTeam(
                    id = "t2",
                    name = "Time Vermelho",
                    memberKeys = listOf("P:${players[2].id}"),
                    wins = 1,
                    draws = 1,
                    losses = 2
                )
            ),
            playerGoals = mapOf(players[0].id to 4),
            playerAssists = mapOf(players[1].id to 3),
            finalized = true
        )
        val config = SeedData.initialClubConfig()

        val teamPayload = ShareContentFactory.teamOfTheWeek(highlights, summary, config, players)
        assertEquals(ShareCategory.TEAM_OF_THE_WEEK, teamPayload.category)
        assertEquals("Time Azul", teamPayload.title)
        assertTrue(teamPayload.statHighlight?.contains("3V • 1E • 0D") == true)
        assertTrue(teamPayload.defaultCaption.contains("3V • 1E • 0D"))
        assertTrue(teamPayload.defaultCaption.contains("4 gols"))

        val scorerPayload = ShareContentFactory.playerHighlight(
            category = ShareCategory.TOP_SCORER,
            badge = "ARTILHEIRO DA SEMANA",
            player = players[0],
            customHighlightPhotoUrl = null,
            highlights = highlights,
            matchSummary = summary,
            clubConfig = config
        )
        assertEquals("4 GOLS NA RODADA", scorerPayload.statHighlight)
        assertTrue(scorerPayload.defaultCaption.contains("4 gols"))
        assertTrue(!scorerPayload.defaultCaption.contains("${players[0].goals} gols"))

        val rankingPayload = ShareContentFactory.seasonRanking(RankingCategory.GOALS, players, config)
        assertEquals(ShareCategory.SEASON_RANKING, rankingPayload.category)
        assertEquals(5, rankingPayload.rows.size)
        assertTrue(rankingPayload.defaultCaption.contains("RANKING DE ARTILHARIA"))
    }
}
