package com.example

import com.example.data.local.SeedData
import com.example.data.model.AppDestination
import com.example.data.model.ClubHighlights
import com.example.data.model.DrawStage
import com.example.data.model.GuestParticipant
import com.example.data.model.MatchSummary
import com.example.data.model.MatchTeam
import com.example.data.model.Player
import com.example.data.model.RankingCategory
import com.example.data.model.SessionRole
import com.example.data.model.UserSessionState
import com.example.data.model.WeeklyDrawState
import com.example.domain.TeamDrawEngine
import com.example.share.ShareCategory
import com.example.share.ShareContentFactory
import com.example.ui.HomePopupState
import com.example.ui.SabadouUiState
import com.example.ui.components.computeInitials
import com.example.ui.components.resolveImageModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ComprehensiveAppTest {

    // -------------------------------------------------------------------------
    // 1. SeedData & Model Invariants
    // -------------------------------------------------------------------------

    @Test
    fun `seed data has 28 valid unique official mensalistas starting at 3_5 stars and zero stats`() {
        val players = SeedData.initialPlayers()
        assertEquals(28, players.size)
        assertEquals(28, players.map { it.id }.toSet().size)
        assertEquals("Sostinho", players.first().name)
        assertEquals("Will", players.last().name)
        assertTrue(players.all { it.name.isNotBlank() })
        assertTrue(players.all { it.stars == 3.5f })
        assertTrue(players.all { it.linkedEmail == null })
        assertTrue(players.all { it.goals == 0 && it.assists == 0 && it.wins == 0 && it.draws == 0 && it.losses == 0 })

        val ids = players.map { it.id }.toSet()
        val highlights = SeedData.initialHighlights()
        assertTrue(highlights.topScorerOfDayId == null || highlights.topScorerOfDayId in ids)
        assertTrue(highlights.topAssistOfDayId == null || highlights.topAssistOfDayId in ids)
        assertTrue(highlights.mvpOfDayId == null || highlights.mvpOfDayId in ids)
    }

    @Test
    fun `navigation destinations have unique routes and include match summary`() {
        val destinations = AppDestination.entries
        assertEquals(destinations.size, destinations.map { it.route }.toSet().size)
        assertTrue(destinations.contains(AppDestination.MATCH_SUMMARY))
        assertEquals("Súmula", AppDestination.MATCH_SUMMARY.label)
    }

    // -------------------------------------------------------------------------
    // 2. TeamDrawEngine Edge Cases & Tiebreakers
    // -------------------------------------------------------------------------

    @Test
    fun `draw engine handles fewer than 5 participants without crashing`() {
        val zeroResult = TeamDrawEngine.generateBalancedTeams(emptyList(), emptyList())
        assertTrue(zeroResult.teams.isEmpty())
        assertTrue(zeroResult.reserves.isEmpty())

        val fourPlayers = SeedData.initialPlayers().take(4)
        val fourResult = TeamDrawEngine.generateBalancedTeams(fourPlayers, emptyList())
        assertTrue(fourResult.teams.isEmpty())
        assertEquals(4, fourResult.reserves.size)
        assertEquals(fourPlayers.map { "P:${it.id}" }.toSet(), fourResult.reserves.toSet())
    }

    @Test
    fun `draw engine preserves every participant with no duplicates`() {
        val players = SeedData.initialPlayers().take(12)
        val guests = listOf(
            GuestParticipant("g1", "Convidado A", 4.5f),
            GuestParticipant("g2", "Convidado B", 2.5f)
        )
        val result = TeamDrawEngine.generateBalancedTeams(players, guests)

        assertEquals(2, result.teams.size)
        assertEquals(4, result.reserves.size)
        val assigned = result.teams.flatMap { it.memberKeys } + result.reserves
        val expected = players.map { "P:${it.id}" } + guests.map { "G:${it.id}" }
        assertEquals(expected.size, assigned.size)
        assertEquals(expected.toSet(), assigned.toSet())
    }

    @Test
    fun `rankingForCategory handles ties with standard competition ranking`() {
        val players = listOf(
            Player(id = 1, name = "Carlos", stars = 4.0f, goals = 10),
            Player(id = 2, name = "Bruno", stars = 4.0f, goals = 10),
            Player(id = 3, name = "Daniel", stars = 3.5f, goals = 8),
            Player(id = 4, name = "Andre", stars = 3.0f, goals = 8),
            Player(id = 5, name = "Eduardo", stars = 3.0f, goals = 2)
        )

        val ranked = TeamDrawEngine.rankingForCategory(players, RankingCategory.GOALS)
        assertEquals(listOf(1, 1, 3, 3, 5), ranked.map { it.first })
        assertEquals(listOf("Bruno", "Carlos", "Andre", "Daniel", "Eduardo"), ranked.map { it.second.name })
    }

    @Test
    fun `playerAllPositions returns all 5 categories and handles unknown player`() {
        val players = SeedData.initialPlayers()
        val positions = TeamDrawEngine.playerAllPositions(players, players.first().id)
        assertEquals(RankingCategory.entries.size, positions.size)
        assertTrue(positions.all { it.totalPlayers == players.size && it.position in 1..players.size })

        val missing = TeamDrawEngine.playerAllPositions(players, 99999L)
        assertEquals(RankingCategory.entries.size, missing.size)
        assertTrue(missing.all { it.value == 0 && it.position == players.size })
    }

    @Test
    fun `teamGoalsInRound sums only player keys and ignores guests or invalid keys`() {
        val team = MatchTeam(
            id = "t1",
            name = "Time A",
            memberKeys = listOf("P:1", "P:2", "G:guest1", "P:invalid", "P:99")
        )
        val goals = mapOf(1L to 3, 2L to 2, 5L to 9)
        assertEquals(5, TeamDrawEngine.teamGoalsInRound(team, goals))
    }

    @Test
    fun `teamAproveitamentoPercent computes accurate percentages`() {
        assertEquals(0, TeamDrawEngine.teamAproveitamentoPercent(MatchTeam("t0", "A", emptyList(), 0, 0, 0)))
        assertEquals(100, TeamDrawEngine.teamAproveitamentoPercent(MatchTeam("t1", "A", emptyList(), 3, 0, 0)))
        assertEquals(0, TeamDrawEngine.teamAproveitamentoPercent(MatchTeam("t2", "B", emptyList(), 0, 0, 4)))
        assertEquals(83, TeamDrawEngine.teamAproveitamentoPercent(MatchTeam("t3", "C", emptyList(), 3, 1, 0))) // 10/12 = 83.3%
        assertEquals(33, TeamDrawEngine.teamAproveitamentoPercent(MatchTeam("t4", "D", emptyList(), 0, 2, 0))) // 2/6 = 33.3%
    }

    @Test
    fun `winningTeamOfRound respects finalized flag and full tiebreaker chain`() {
        val emptySummary = MatchSummary(teams = emptyList(), finalized = true)
        assertNull(TeamDrawEngine.winningTeamOfRound(emptySummary))

        val unfinalizedNoResults = MatchSummary(
            teams = listOf(MatchTeam("t1", "Time A", listOf("P:1"))),
            finalized = false
        )
        assertNull(TeamDrawEngine.winningTeamOfRound(unfinalizedNoResults))

        // Same points (6), Team B has more wins (2W 0D 1L = 6pts vs 1W 3D 0L = 6pts) -> Team B wins
        val teamA = MatchTeam("t1", "Time A", listOf("P:1"), wins = 1, draws = 3, losses = 0)
        val teamB = MatchTeam("t2", "Time B", listOf("P:2"), wins = 2, draws = 0, losses = 1)
        val tieByWins = MatchSummary(teams = listOf(teamA, teamB), finalized = true)
        assertEquals("t2", TeamDrawEngine.winningTeamOfRound(tieByWins)?.id)

        // Same points, same wins, same losses -> tiebreaker by round goals
        val teamC = MatchTeam("t3", "Time C", listOf("P:1"), wins = 2, draws = 1, losses = 0)
        val teamD = MatchTeam("t4", "Time D", listOf("P:2"), wins = 2, draws = 1, losses = 0)
        val tieByGoals = MatchSummary(
            teams = listOf(teamC, teamD),
            playerGoals = mapOf(1L to 2, 2L to 5),
            finalized = true
        )
        assertEquals("t4", TeamDrawEngine.winningTeamOfRound(tieByGoals)?.id)
        assertEquals("t4", TeamDrawEngine.playerTeamInRound(tieByGoals, 2L)?.id)
        assertNull(TeamDrawEngine.playerTeamInRound(tieByGoals, 999L))
    }

    // -------------------------------------------------------------------------
    // 3. ShareContentFactory Complete Coverage
    // -------------------------------------------------------------------------

    @Test
    fun `share content handles singular and plural weekly stats and null fallbacks`() {
        val players = SeedData.initialPlayers()
        val p1 = players[0].copy(goals = 30, assists = 20)
        val p2 = players[1].copy(goals = 15, assists = 25)
        val config = SeedData.initialClubConfig()
        val highlights = ClubHighlights(
            roundLabel = "Rodada #20 • Sábado",
            topScorerOfDayId = p1.id,
            topAssistOfDayId = p2.id,
            mvpOfDayId = null,
            topScorerPhotoUrl = "https://example.com/scorer.jpg"
        )
        val summary = MatchSummary(
            roundLabel = "Rodada #20 • Sábado",
            teams = listOf(
                MatchTeam("t1", "Time A", listOf("P:${p1.id}", "G:g1"), wins = 2, draws = 1, losses = 0),
                MatchTeam("t2", "Time B", listOf("P:${p2.id}"), wins = 1, draws = 0, losses = 2)
            ),
            playerGoals = mapOf(p1.id to 1),
            playerAssists = mapOf(p2.id to 1),
            finalized = true
        )

        // Singular 1 gol (NOT season 30 gols)
        val scorerCard = ShareContentFactory.playerHighlight(
            category = ShareCategory.TOP_SCORER,
            badge = "ARTILHEIRO DA SEMANA",
            player = p1,
            customHighlightPhotoUrl = highlights.topScorerPhotoUrl,
            highlights = highlights,
            matchSummary = summary,
            clubConfig = config
        )
        assertEquals("1 GOL NA RODADA", scorerCard.statHighlight)
        assertEquals("https://example.com/scorer.jpg", scorerCard.heroPhotoUrl)
        assertTrue(scorerCard.defaultCaption.contains("1 gol"))
        assertFalse(scorerCard.defaultCaption.contains("30 gols"))

        // Singular 1 assistência (NOT season 25 assistências)
        val assistCard = ShareContentFactory.playerHighlight(
            category = ShareCategory.TOP_ASSIST,
            badge = "LÍDER DE ASSISTÊNCIAS",
            player = p2,
            customHighlightPhotoUrl = null,
            highlights = highlights,
            matchSummary = summary,
            clubConfig = config
        )
        assertEquals("1 ASSISTÊNCIA NA RODADA", assistCard.statHighlight)
        assertEquals("ASS", assistCard.rows.first().rankOrBadge)
        assertTrue(assistCard.defaultCaption.contains("1 assistência"))

        // Null MVP fallback
        val nullMvpCard = ShareContentFactory.playerHighlight(
            category = ShareCategory.MVP,
            badge = "CRAQUE DO DIA",
            player = null,
            customHighlightPhotoUrl = null,
            highlights = highlights,
            matchSummary = summary,
            clubConfig = config
        )
        assertEquals("A definir", nullMvpCard.title)
        assertTrue(nullMvpCard.rows.isEmpty())

        // Weekly overview hero photo falls back to topScorerPhotoUrl when team & mvp photos are null
        val overview = ShareContentFactory.weeklyHighlightsOverview(highlights, summary, config, players)
        assertEquals(ShareCategory.WEEKLY_HIGHLIGHTS, overview.category)
        assertEquals("https://example.com/scorer.jpg", overview.heroPhotoUrl)
        assertTrue(overview.defaultCaption.contains("Time A"))

        // My stats
        val myStats = ShareContentFactory.myStats(p1, players, config)
        assertEquals(ShareCategory.MY_STATS, myStats.category)
        assertEquals(5, myStats.rows.size)
        assertTrue(myStats.statHighlight?.contains("30G") == true)

        // Match day teams draft vs finalized
        val finalizedCard = ShareContentFactory.matchDayTeams(summary, summary.teams, players, config)
        assertEquals("SÚMULA OFICIAL", finalizedCard.badge)
        assertTrue(finalizedCard.defaultCaption.contains("Convidado"))

        val draftCard = ShareContentFactory.matchDayTeams(summary.copy(finalized = false), summary.teams, players, config)
        assertEquals("TIMES SORTEADOS", draftCard.badge)

        // All 5 season rankings generate valid top-5 payloads
        for (category in RankingCategory.entries) {
            val rankCard = ShareContentFactory.seasonRanking(category, players, config)
            assertEquals(ShareCategory.SEASON_RANKING, rankCard.category)
            assertEquals(5, rankCard.rows.size)
            assertTrue(rankCard.defaultCaption.contains("🥇"))
        }
    }

    // -------------------------------------------------------------------------
    // 4. UI State, Popups & Usability Helpers
    // -------------------------------------------------------------------------

    @Test
    fun `SabadouUiState popup lifecycle handles dismissal, guest count, reserves and signature changes`() {
        val currentYm = com.example.domain.DuesEngine.currentYearMonth()
        val players = SeedData.initialPlayers()
        val p0 = players[0].copy(linkedEmail = "p0@example.com", paidUntilMonth = currentYm)
        val p1 = players[1].copy(linkedEmail = null)
        val roster = listOf(p0, p1) + players.drop(2)

        val pollState = SabadouUiState(
            isReady = true,
            currentYearMonth = currentYm,
            session = UserSessionState(role = SessionRole.PLAYER, loggedInPlayerId = p0.id),
            players = roster,
            drawState = WeeklyDrawState(
                stage = DrawStage.POLL_OPEN,
                pollQuestion = "Quem vai sábado 16h?",
                votes = mapOf(p1.id to true),
                guests = listOf(GuestParticipant("g1", "Zé", 3.5f))
            )
        )

        // Available slots filters out linked player
        assertFalse(pollState.availableSlots.any { it.id == p0.id })
        assertTrue(pollState.availableSlots.any { it.id == p1.id })
        assertEquals(p0.id, pollState.loggedInPlayer?.id)

        // Unvoted player sees popup with confirmedCount = 1 player + 1 guest = 2
        val unvotedPopup = pollState.activeHomePopup
        assertTrue(unvotedPopup is HomePopupState.UnvotedPoll)
        assertEquals(2, (unvotedPopup as HomePopupState.UnvotedPoll).confirmedCount)

        // Dismissing hides popup for same poll signature
        val dismissedState = pollState.copy(
            session = pollState.session.copy(dismissedPollSignature = unvotedPopup.signature)
        )
        assertEquals(HomePopupState.None, dismissedState.activeHomePopup)

        // Changing poll question invalidates dismissal so player gets notified again
        val newPollState = dismissedState.copy(
            drawState = dismissedState.drawState.copy(pollQuestion = "Pelada especial domingo 10h?")
        )
        assertTrue(newPollState.activeHomePopup is HomePopupState.UnvotedPoll)
        assertNotEquals(unvotedPopup.signature, newPollState.pollSignature)

        // Voting "No" (false) also counts as voted and clears popup
        val votedNoState = pollState.copy(
            drawState = pollState.drawState.copy(votes = pollState.drawState.votes + (p0.id to false))
        )
        assertEquals(HomePopupState.None, votedNoState.activeHomePopup)

        // Published teams where player is NOT in any team (reserve) -> playerTeamName is null
        val teams = listOf(MatchTeam("t1", "Time A", listOf("P:${p1.id}")))
        val reserveTeamsState = SabadouUiState(
            isReady = true,
            session = UserSessionState(role = SessionRole.PLAYER, loggedInPlayerId = p0.id),
            players = roster,
            drawState = WeeklyDrawState(stage = DrawStage.MATCH_DAY_PUBLISHED, teams = teams),
            matchSummary = MatchSummary(roundLabel = "Rodada #21", teams = teams)
        )
        val reservePopup = reserveTeamsState.activeHomePopup
        assertTrue(reservePopup is HomePopupState.TeamsDrawnUnseen)
        assertNull((reservePopup as HomePopupState.TeamsDrawnUnseen).playerTeamName)

        // Role NONE never gets popups
        val guestSessionState = pollState.copy(session = UserSessionState(role = SessionRole.NONE))
        assertEquals(HomePopupState.None, guestSessionState.activeHomePopup)
    }

    @Test
    fun `computeInitials and resolveImageModel handle all input edge cases cleanly`() {
        assertEquals("SF", computeInitials(""))
        assertEquals("SF", computeInitials("   "))
        assertEquals("GA", computeInitials("Gabriel"))
        assertEquals("BB", computeInitials("Bruno Barbosa"))
        assertEquals("MS", computeInitials("Marcos \"Muralha\" Souza"))

        assertNull(resolveImageModel(null))
        assertNull(resolveImageModel("   "))
        assertEquals("https://ucphycdgulafgytapssh.supabase.co/test.png", resolveImageModel(" https://ucphycdgulafgytapssh.supabase.co/test.png "))
        assertEquals("http://example.com/a.jpg", resolveImageModel("http://example.com/a.jpg"))
        assertEquals("content://media/picker/0/123", resolveImageModel("content://media/picker/0/123"))
        assertNull(resolveImageModel("/definitely/nonexistent/path/avatar.jpg"))
    }
}
